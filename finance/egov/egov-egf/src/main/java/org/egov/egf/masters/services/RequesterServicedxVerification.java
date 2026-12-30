/*
 *    eGov  SmartCity eGovernance suite aims to improve the internal efficiency,transparency,
 *    accountability and the service delivery of the government  organizations.
 *
 *     Copyright (C) 2026  eGovernments Foundation
 *
 *     The updated version of eGov suite of products as by eGovernments Foundation
 *     is available at http://www.egovernments.org
 *
 *     This program is free software: you can redistribute it and/or modify
 *     it under the terms of the GNU General Public License as published by
 *     the Free Software Foundation, either version 3 of the License, or
 *     any later version.
 *
 *     This program is distributed in the hope that it will be useful,
 *     but WITHOUT ANY WARRANTY; without even the implied warranty of
 *     MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *     GNU General Public License for more details.
 *
 *     You should have received a copy of the GNU General Public License
 *     along with this program. If not, see http://www.gnu.org/licenses/ or
 *     http://www.gnu.org/licenses/gpl.html .
 */
package org.egov.egf.masters.services;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

import org.apache.commons.lang3.StringUtils;
import org.apache.log4j.Logger;
import org.egov.infra.microservice.models.UserInfo;
import org.egov.infra.microservice.utils.MicroserviceUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * Shared client service for validating GSTIN, PAN, and IFSC codes via {@code requester-services-dx}.
 *
 * <p>Base endpoint, relative paths, and HTTP timeouts are configured in
 * {@code egov-egi/src/main/resources/config/application-config.properties}:</p>
 * <ul>
 *   <li>{@code egov.requester.services.dx.endpoint}</li>
 *   <li>{@code egov.services.requester.dx.gst.search.url}</li>
 *   <li>{@code egov.services.requester.dx.pan.verify.url}</li>
 *   <li>{@code egov.services.requester.dx.ifsc.search.url}</li>
 *   <li>{@code egov.requester.services.dx.connect.timeout}</li>
 *   <li>{@code egov.requester.services.dx.read.timeout}</li>
 * </ul>
 *
 * <p>When GSTIN verification succeeds, {@code taxpayerDetails.state} is returned directly (uppercased to
 * match existing Finance master conventions), removing the need for hardcoded GST state-code maps.</p>
 */
@Service
public class RequesterServicedxVerification {

    private static final Logger LOGGER = Logger.getLogger(RequesterServicedxVerification.class);

    private static final String DEFAULT_DX_ENDPOINT = "http://localhost:8280/";
    private static final int DEFAULT_CONNECT_TIMEOUT_MS = 5000;
    private static final int DEFAULT_READ_TIMEOUT_MS = 10000;

    private static final String DEFAULT_GST_SEARCH_PATH = "requester-services-dx/gst/v1/_search";
    private static final String DEFAULT_PAN_VERIFY_PATH = "requester-services-dx/pan/v1/_verify";
    private static final String DEFAULT_IFSC_SEARCH_PATH = "requester-services-dx/ifsc/v1/_search";

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    @Autowired
    private Environment environment;

    @Autowired
    private MicroserviceUtils microserviceUtils;

    /**
     * Verifies a 15-character GSTIN via {@code POST /gst/v1/_search}.
     *
     * @param gstin    GSTIN to verify
     * @param tenantId optional tenant ID (falls back to current logged-in tenant if blank)
     * @return structured {@link GstVerificationResult}
     */
    public GstVerificationResult verifyGstin(final String gstin, final String tenantId) {
        return verifyGstin(gstin, tenantId, null);
    }

    /**
     * Verifies a 15-character GSTIN via {@code POST /gst/v1/_search}, forwarding an optional
     * caller {@link UserInfo} for REST requests (falling back to the logged-in session user).
     *
     * @param gstin          GSTIN to verify
     * @param tenantId       optional tenant ID (falls back to current logged-in tenant if blank)
     * @param callerUserInfo optional caller {@link UserInfo} carrying {@code uuid}
     * @return structured {@link GstVerificationResult}
     */
    public GstVerificationResult verifyGstin(final String gstin, final String tenantId, final UserInfo callerUserInfo) {
        final GstVerificationResult result = new GstVerificationResult();
        final String normalizedGstin = normalizeUpper(gstin);
        if (StringUtils.isBlank(normalizedGstin)) {
            result.setVerified(false);
            result.setServiceAvailable(true);
            result.setErrorCode("GSTIN_EMPTY");
            result.setErrorMessage("GSTIN is required.");
            return result;
        }

        final Map<String, Object> body = new LinkedHashMap<>();
        body.put("RequestInfo", buildRequestInfo("gst-verify-" + System.currentTimeMillis(), callerUserInfo));
        body.put("gstin", normalizedGstin);
        body.put("tenantId", resolveTenantId(tenantId));

        final String url = buildDxUrl("egov.services.requester.dx.gst.search.url", DEFAULT_GST_SEARCH_PATH);
        try {
            final JsonNode root = postJson(url, body);
            final boolean isVerified = root.path("isVerified").asBoolean(false);
            result.setVerified(isVerified);
            result.setServiceAvailable(true);
            result.setMock(root.path("isMock").asBoolean(false));
            result.setSource(textOrNull(root, "source"));

            if (isVerified) {
                final JsonNode details = root.path("taxpayerDetails");
                if (!details.isMissingNode() && !details.isNull()) {
                    result.setGstin(normalizeUpper(textOrNull(details, "gstin")));
                    result.setPan(normalizeUpper(textOrNull(details, "pan")));
                    result.setLegalName(textOrNull(details, "legalName"));
                    result.setTradeName(textOrNull(details, "tradeName"));
                    result.setStatus(textOrNull(details, "status"));
                    final String rawState = textOrNull(details, "state");
                    result.setStateRaw(rawState);
                    result.setState(normalizeUpper(rawState));
                    result.setStateCode(textOrNull(details, "stateCode"));
                }
            } else {
                populateError(root, result, "GSTIN_VERIFICATION_FAILED",
                        "GSTIN could not be verified.");
            }
        } catch (final HttpStatusCodeException ex) {
            LOGGER.warn("GSTIN verification HTTP error (" + ex.getStatusCode() + ") for " + mask(normalizedGstin, 4, 3));
            handleHttpError(ex, result, "GSTIN_VERIFICATION_FAILED", "GSTIN verification failed.");
        } catch (final ResourceAccessException ex) {
            LOGGER.warn("GSTIN verification service unreachable at " + url + ": " + ex.getMessage());
            result.setVerified(false);
            result.setServiceAvailable(false);
            result.setErrorCode("DX_SERVICE_UNAVAILABLE");
            result.setErrorMessage("Verification service is temporarily unavailable.");
        } catch (final Exception ex) {
            LOGGER.error("Unexpected error during GSTIN verification", ex);
            result.setVerified(false);
            result.setServiceAvailable(false);
            result.setErrorCode("DX_SERVICE_ERROR");
            result.setErrorMessage("Unable to verify GSTIN at this moment.");
        }
        return result;
    }

    /**
     * Verifies a 10-character PAN via {@code POST /pan/v1/_verify}.
     *
     * @param pan      PAN number to verify
     * @param fullName optional legal/holder name for match check
     * @param tenantId optional tenant ID (falls back to current logged-in tenant if blank)
     * @return structured {@link PanVerificationResult}
     */
    public PanVerificationResult verifyPan(final String pan, final String fullName, final String tenantId) {
        return verifyPan(pan, fullName, tenantId, null);
    }

    /**
     * Verifies a 10-character PAN via {@code POST /pan/v1/_verify}, forwarding an optional
     * caller {@link UserInfo} for REST requests (falling back to the logged-in session user).
     *
     * @param pan            PAN number to verify
     * @param fullName       optional legal/holder name for match check
     * @param tenantId       optional tenant ID (falls back to current logged-in tenant if blank)
     * @param callerUserInfo optional caller {@link UserInfo} carrying {@code uuid}
     * @return structured {@link PanVerificationResult}
     */
    public PanVerificationResult verifyPan(final String pan, final String fullName, final String tenantId,
            final UserInfo callerUserInfo) {
        final PanVerificationResult result = new PanVerificationResult();
        final String normalizedPan = normalizeUpper(pan);
        if (StringUtils.isBlank(normalizedPan)) {
            result.setVerified(false);
            result.setServiceAvailable(true);
            result.setErrorCode("PAN_EMPTY");
            result.setErrorMessage("PAN is required.");
            return result;
        }

        final Map<String, Object> body = new LinkedHashMap<>();
        body.put("RequestInfo", buildRequestInfo("pan-verify-" + System.currentTimeMillis(), callerUserInfo));
        body.put("pan", normalizedPan);
        if (StringUtils.isNotBlank(fullName)) {
            body.put("fullName", fullName.trim());
        }
        body.put("tenantId", resolveTenantId(tenantId));

        final String url = buildDxUrl("egov.services.requester.dx.pan.verify.url", DEFAULT_PAN_VERIFY_PATH);
        try {
            final JsonNode root = postJson(url, body);
            final boolean isVerified = root.path("isVerified").asBoolean(false);
            result.setVerified(isVerified);
            result.setServiceAvailable(true);
            result.setMock(root.path("isMock").asBoolean(false));
            result.setSource(textOrNull(root, "source"));

            if (isVerified) {
                final JsonNode details = root.path("panDetails");
                if (!details.isMissingNode() && !details.isNull()) {
                    result.setFullName(textOrNull(details, "fullName"));
                    result.setCategory(textOrNull(details, "category"));
                    result.setStatus(textOrNull(details, "status"));
                    if (details.has("nameMatched") && !details.get("nameMatched").isNull()) {
                        result.setNameMatched(details.get("nameMatched").asBoolean());
                    }
                }
            } else {
                populateError(root, result, "PAN_VERIFICATION_FAILED",
                        "PAN could not be verified.");
            }
        } catch (final HttpStatusCodeException ex) {
            LOGGER.warn("PAN verification HTTP error (" + ex.getStatusCode() + ") for " + mask(normalizedPan, 5, 1));
            handleHttpError(ex, result, "PAN_VERIFICATION_FAILED", "PAN verification failed.");
        } catch (final ResourceAccessException ex) {
            LOGGER.warn("PAN verification service unreachable at " + url + ": " + ex.getMessage());
            result.setVerified(false);
            result.setServiceAvailable(false);
            result.setErrorCode("DX_SERVICE_UNAVAILABLE");
            result.setErrorMessage("Verification service is temporarily unavailable.");
        } catch (final Exception ex) {
            LOGGER.error("Unexpected error during PAN verification", ex);
            result.setVerified(false);
            result.setServiceAvailable(false);
            result.setErrorCode("DX_SERVICE_ERROR");
            result.setErrorMessage("Unable to verify PAN at this moment.");
        }
        return result;
    }

    /**
     * Looks up bank and branch details for an 11-character IFSC code via {@code POST /ifsc/v1/_search}.
     *
     * @param ifsc     IFSC code to validate/lookup
     * @param tenantId optional tenant ID (falls back to current logged-in tenant if blank)
     * @return structured {@link IfscLookupResult}
     */
    public IfscLookupResult lookupIfsc(final String ifsc, final String tenantId) {
        return lookupIfsc(ifsc, tenantId, null);
    }

    /**
     * Looks up bank and branch details for an 11-character IFSC code via {@code POST /ifsc/v1/_search},
     * forwarding an optional caller {@link UserInfo} for REST requests (falling back to the logged-in session user).
     *
     * @param ifsc           IFSC code to validate/lookup
     * @param tenantId       optional tenant ID (falls back to current logged-in tenant if blank)
     * @param callerUserInfo optional caller {@link UserInfo} carrying {@code uuid}
     * @return structured {@link IfscLookupResult}
     */
    public IfscLookupResult lookupIfsc(final String ifsc, final String tenantId, final UserInfo callerUserInfo) {
        final IfscLookupResult result = new IfscLookupResult();
        final String normalizedIfsc = normalizeUpper(ifsc);
        if (StringUtils.isBlank(normalizedIfsc)) {
            result.setVerified(false);
            result.setServiceAvailable(true);
            result.setErrorCode("IFSC_EMPTY");
            result.setErrorMessage("IFSC code is required.");
            return result;
        }

        final Map<String, Object> body = new LinkedHashMap<>();
        body.put("RequestInfo", buildRequestInfo("ifsc-lookup-" + System.currentTimeMillis(), callerUserInfo));
        body.put("ifsc", normalizedIfsc);
        final String resolvedTenant = resolveTenantId(tenantId);
        if (StringUtils.isNotBlank(resolvedTenant)) {
            body.put("tenantId", resolvedTenant);
        }

        final String url = buildDxUrl("egov.services.requester.dx.ifsc.search.url", DEFAULT_IFSC_SEARCH_PATH);
        try {
            final JsonNode root = postJson(url, body);
            final JsonNode details = root.path("bankDetails");
            final boolean hasDetails = !details.isMissingNode() && !details.isNull()
                    && StringUtils.isNotBlank(textOrNull(details, "ifsc"));
            final boolean isVerified = root.has("isVerified") ? root.path("isVerified").asBoolean(hasDetails) : hasDetails;
            result.setVerified(isVerified);
            result.setServiceAvailable(true);
            result.setSource(textOrNull(root, "source"));

            if (isVerified && !details.isMissingNode() && !details.isNull()) {
                result.setIfsc(normalizeUpper(textOrNull(details, "ifsc")));
                result.setBank(textOrNull(details, "bank"));
                result.setBankCode(textOrNull(details, "bankCode"));
                result.setBranch(textOrNull(details, "branch"));
                result.setAddress(textOrNull(details, "address"));
                result.setCity(textOrNull(details, "city"));
                result.setDistrict(textOrNull(details, "district"));
                result.setState(normalizeUpper(textOrNull(details, "state")));
                result.setMicr(textOrNull(details, "micr"));
            } else {
                populateError(root, result, "IFSC_NOT_FOUND",
                        "IFSC code is invalid or not found.");
            }
        } catch (final HttpStatusCodeException ex) {
            LOGGER.warn("IFSC lookup HTTP error (" + ex.getStatusCode() + ") for " + normalizedIfsc);
            handleHttpError(ex, result, "IFSC_NOT_FOUND", "IFSC code is invalid or not found.");
        } catch (final ResourceAccessException ex) {
            LOGGER.warn("IFSC lookup service unreachable at " + url + ": " + ex.getMessage());
            result.setVerified(false);
            result.setServiceAvailable(false);
            result.setErrorCode("DX_SERVICE_UNAVAILABLE");
            result.setErrorMessage("IFSC lookup service is temporarily unavailable.");
        } catch (final Exception ex) {
            LOGGER.error("Unexpected error during IFSC lookup", ex);
            result.setVerified(false);
            result.setServiceAvailable(false);
            result.setErrorCode("DX_SERVICE_ERROR");
            result.setErrorMessage("Unable to verify IFSC code at this moment.");
        }
        return result;
    }

    private JsonNode postJson(final String url, final Map<String, Object> body) throws Exception {
        final HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setAccept(Collections.singletonList(MediaType.APPLICATION_JSON));
        final HttpEntity<Map<String, Object>> entity = new HttpEntity<>(body, headers);
        final ResponseEntity<String> response = createRestTemplate().postForEntity(url, entity, String.class);
        final String responseBody = response.getBody();
        if (StringUtils.isBlank(responseBody)) {
            return OBJECT_MAPPER.createObjectNode();
        }
        return OBJECT_MAPPER.readTree(responseBody);
    }

    private RestTemplate createRestTemplate() {
        final SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(getIntProperty("egov.requester.services.dx.connect.timeout", DEFAULT_CONNECT_TIMEOUT_MS));
        factory.setReadTimeout(getIntProperty("egov.requester.services.dx.read.timeout", DEFAULT_READ_TIMEOUT_MS));
        return new RestTemplate(factory);
    }

    private String buildDxUrl(final String pathProperty, final String defaultPath) {
        String endpoint = environment != null ? environment.getProperty("egov.requester.services.dx.endpoint") : null;
        if (StringUtils.isBlank(endpoint)) {
            endpoint = DEFAULT_DX_ENDPOINT;
        }
        endpoint = endpoint.trim();
        if (!endpoint.endsWith("/")) {
            endpoint = endpoint + "/";
        }
        String path = environment != null ? environment.getProperty(pathProperty) : null;
        if (StringUtils.isBlank(path)) {
            path = defaultPath;
        }
        path = path.trim();
        while (path.startsWith("/")) {
            path = path.substring(1);
        }
        return endpoint + path;
    }

    private int getIntProperty(final String key, final int defaultValue) {
        if (environment == null) {
            return defaultValue;
        }
        final String raw = environment.getProperty(key);
        if (StringUtils.isBlank(raw)) {
            return defaultValue;
        }
        try {
            return Integer.parseInt(raw.trim());
        } catch (final NumberFormatException ex) {
            return defaultValue;
        }
    }

    private String resolveTenantId(final String tenantId) {
        if (StringUtils.isNotBlank(tenantId)) {
            return tenantId.trim();
        }
        if (microserviceUtils != null) {
            try {
                final String current = microserviceUtils.getTenentId();
                if (StringUtils.isNotBlank(current)) {
                    return current.trim();
                }
            } catch (final Exception ex) {
                LOGGER.debug("Unable to resolve tenantId from MicroserviceUtils: " + ex.getMessage());
            }
        }
        return "pg";
    }

    private Map<String, Object> buildRequestInfo(final String msgId, final UserInfo callerUserInfo) {
        final Map<String, Object> requestInfo = new LinkedHashMap<>();
        requestInfo.put("apiId", "Rainmaker");
        requestInfo.put("ver", ".01");
        requestInfo.put("ts", System.currentTimeMillis());
        requestInfo.put("msgId", msgId);
        if (callerUserInfo != null && StringUtils.isNotBlank(callerUserInfo.getUuid())) {
            requestInfo.put("userInfo", callerUserInfo);
        } else if (microserviceUtils != null) {
            try {
                final UserInfo userInfo = microserviceUtils.getUserInfo();
                if (userInfo != null) {
                    requestInfo.put("userInfo", userInfo);
                }
            } catch (final Exception ex) {
                LOGGER.debug("Unable to resolve userInfo from MicroserviceUtils: " + ex.getMessage());
            }
        }
        return requestInfo;
    }

    private void handleHttpError(final HttpStatusCodeException ex, final BaseVerificationResult result,
            final String defaultCode, final String defaultMessage) {
        result.setVerified(false);
        result.setServiceAvailable(ex.getStatusCode().is4xxClientError());
        final String responseBody = ex.getResponseBodyAsString();
        if (StringUtils.isNotBlank(responseBody)) {
            try {
                final JsonNode root = OBJECT_MAPPER.readTree(responseBody);
                populateError(root, result, defaultCode, defaultMessage);
                return;
            } catch (final Exception parseEx) {
                LOGGER.debug("Could not parse DX error response: " + parseEx.getMessage());
            }
        }
        result.setErrorCode(defaultCode);
        result.setErrorMessage(defaultMessage);
    }

    private void populateError(final JsonNode root, final BaseVerificationResult result,
            final String defaultCode, final String defaultMessage) {
        final JsonNode errorDetails = root.path("errorDetails");
        if (!errorDetails.isMissingNode() && !errorDetails.isNull()) {
            result.setErrorCode(StringUtils.defaultIfBlank(textOrNull(errorDetails, "errorCode"), defaultCode));
            result.setErrorMessage(StringUtils.defaultIfBlank(textOrNull(errorDetails, "errorMessage"), defaultMessage));
            return;
        }
        final JsonNode errors = root.path("Errors");
        if (errors.isArray() && errors.size() > 0) {
            final JsonNode first = errors.get(0);
            result.setErrorCode(StringUtils.defaultIfBlank(textOrNull(first, "code"), defaultCode));
            result.setErrorMessage(StringUtils.defaultIfBlank(textOrNull(first, "message"), defaultMessage));
            return;
        }
        result.setErrorCode(defaultCode);
        result.setErrorMessage(defaultMessage);
    }

    private static String textOrNull(final JsonNode node, final String field) {
        if (node == null || node.isMissingNode() || node.isNull()) {
            return null;
        }
        final JsonNode value = node.get(field);
        if (value == null || value.isNull()) {
            return null;
        }
        final String text = value.asText();
        return StringUtils.isBlank(text) ? null : text.trim();
    }

    private static String normalizeUpper(final String value) {
        return StringUtils.isBlank(value) ? null : value.trim().toUpperCase();
    }

    private static String mask(final String value, final int prefixLen, final int suffixLen) {
        if (value == null || value.length() <= prefixLen + suffixLen) {
            return "****";
        }
        return value.substring(0, prefixLen) + "****" + value.substring(value.length() - suffixLen);
    }

    /** Base verification result returned by {@link RequesterServicedxVerification}. */
    public static class BaseVerificationResult {
        private boolean verified;
        private boolean serviceAvailable;
        private boolean mock;
        private String source;
        private String errorCode;
        private String errorMessage;

        public boolean isVerified() {
            return verified;
        }

        public void setVerified(final boolean verified) {
            this.verified = verified;
        }

        public boolean isServiceAvailable() {
            return serviceAvailable;
        }

        public void setServiceAvailable(final boolean serviceAvailable) {
            this.serviceAvailable = serviceAvailable;
        }

        public boolean isMock() {
            return mock;
        }

        public void setMock(final boolean mock) {
            this.mock = mock;
        }

        public String getSource() {
            return source;
        }

        public void setSource(final String source) {
            this.source = source;
        }

        public String getErrorCode() {
            return errorCode;
        }

        public void setErrorCode(final String errorCode) {
            this.errorCode = errorCode;
        }

        public String getErrorMessage() {
            return errorMessage;
        }

        public void setErrorMessage(final String errorMessage) {
            this.errorMessage = errorMessage;
        }
    }

    /** Result of {@code POST /gst/v1/_search}. */
    public static class GstVerificationResult extends BaseVerificationResult {
        private String gstin;
        private String pan;
        private String legalName;
        private String tradeName;
        private String status;
        private String state;
        private String stateRaw;
        private String stateCode;

        public String getGstin() {
            return gstin;
        }

        public void setGstin(final String gstin) {
            this.gstin = gstin;
        }

        public String getPan() {
            return pan;
        }

        public void setPan(final String pan) {
            this.pan = pan;
        }

        public String getLegalName() {
            return legalName;
        }

        public void setLegalName(final String legalName) {
            this.legalName = legalName;
        }

        public String getTradeName() {
            return tradeName;
        }

        public void setTradeName(final String tradeName) {
            this.tradeName = tradeName;
        }

        public String getStatus() {
            return status;
        }

        public void setStatus(final String status) {
            this.status = status;
        }

        public String getState() {
            return state;
        }

        public void setState(final String state) {
            this.state = state;
        }

        public String getStateRaw() {
            return stateRaw;
        }

        public void setStateRaw(final String stateRaw) {
            this.stateRaw = stateRaw;
        }

        public String getStateCode() {
            return stateCode;
        }

        public void setStateCode(final String stateCode) {
            this.stateCode = stateCode;
        }
    }

    /** Result of {@code POST /pan/v1/_verify}. */
    public static class PanVerificationResult extends BaseVerificationResult {
        private String fullName;
        private String category;
        private String status;
        private Boolean nameMatched;

        public String getFullName() {
            return fullName;
        }

        public void setFullName(final String fullName) {
            this.fullName = fullName;
        }

        public String getCategory() {
            return category;
        }

        public void setCategory(final String category) {
            this.category = category;
        }

        public String getStatus() {
            return status;
        }

        public void setStatus(final String status) {
            this.status = status;
        }

        public Boolean getNameMatched() {
            return nameMatched;
        }

        public void setNameMatched(final Boolean nameMatched) {
            this.nameMatched = nameMatched;
        }
    }

    /** Result of {@code POST /ifsc/v1/_search}. */
    public static class IfscLookupResult extends BaseVerificationResult {
        private String ifsc;
        private String bank;
        private String bankCode;
        private String branch;
        private String address;
        private String city;
        private String district;
        private String state;
        private String micr;

        public String getIfsc() {
            return ifsc;
        }

        public void setIfsc(final String ifsc) {
            this.ifsc = ifsc;
        }

        public String getBank() {
            return bank;
        }

        public void setBank(final String bank) {
            this.bank = bank;
        }

        public String getBankCode() {
            return bankCode;
        }

        public void setBankCode(final String bankCode) {
            this.bankCode = bankCode;
        }

        public String getBranch() {
            return branch;
        }

        public void setBranch(final String branch) {
            this.branch = branch;
        }

        public String getAddress() {
            return address;
        }

        public void setAddress(final String address) {
            this.address = address;
        }

        public String getCity() {
            return city;
        }

        public void setCity(final String city) {
            this.city = city;
        }

        public String getDistrict() {
            return district;
        }

        public void setDistrict(final String district) {
            this.district = district;
        }

        public String getState() {
            return state;
        }

        public void setState(final String state) {
            this.state = state;
        }

        public String getMicr() {
            return micr;
        }

        public void setMicr(final String micr) {
            this.micr = micr;
        }
    }
}
