package org.egov.vendor.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.egov.common.contract.request.RequestInfo;
import org.egov.tracer.model.CustomException;
import org.egov.vendor.config.VendorConfiguration;
import org.egov.vendor.repository.ServiceRequestRepository;
import org.egov.vendor.web.models.SearchCriteria;
import org.egov.vendor.web.models.VendorAdditionalDetails;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static org.egov.vendor.service.VendorRules.blank;

/** Direct pass-through adapter for FA vendor create, update and search calls to Finance. */
@Slf4j
@Service
@RequiredArgsConstructor
public class FinanceVendorService {

    static final List<String> WORKS_ONLY = List.of("narration");

    private final VendorConfiguration config;
    private final ServiceRequestRepository client;
    private final ObjectMapper mapper;

    private CustomException unavailable(String message) {
        return new CustomException("VC11", message);
    }

    /** Direct pass-through to Finance for FA create/update without storing locally. */
    void forward(RequestInfo info, VendorAdditionalDetails v, boolean create, String requestId) {
        boolean contractor = "CONTRACTOR".equalsIgnoreCase(v.getVendorType());
        String path = contractor
                ? (create ? config.getFinanceContractorCreatePath() : config.getFinanceContractorUpdatePath())
                : (create ? config.getFinanceSupplierCreatePath() : config.getFinanceSupplierUpdatePath());
        if (blank(config.getFinanceHost())) {
            throw unavailable("Finance host (vendor.finance.host) is not configured");
        }
        if (blank(path)) {
            throw unavailable("Finance endpoint path is not configured for "
                    + v.getVendorType() + " " + (create ? "create" : "update"));
        }
        ObjectNode shared = mapper.valueToTree(v);
        for (var field : WORKS_ONLY) {
            shared.remove(field);
        }
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("RequestInfo", info);
        payload.put("VendorAdditionalDetails", shared);
        payload.put("requestId", requestId);

        invoke(path, payload);
    }

    /** Forward FA search to Finance contractor/supplier search endpoint(s). */
    List<VendorAdditionalDetails> search(RequestInfo info, SearchCriteria criteria) {
        List<String> types = blank(criteria.getVendorType())
                ? List.of("CONTRACTOR", "SUPPLIER")
                : List.of(criteria.getVendorType().trim().toUpperCase(Locale.ROOT));
        List<VendorAdditionalDetails> results = new ArrayList<>();
        for (String type : types) {
            String path = "CONTRACTOR".equals(type)
                    ? config.getFinanceContractorSearchPath()
                    : config.getFinanceSupplierSearchPath();
            if (blank(config.getFinanceHost())) {
                throw unavailable("Finance host (vendor.finance.host) is not configured");
            }
            if (blank(path)) {
                throw unavailable("Finance search path is not configured for " + type);
            }
            var builder = UriComponentsBuilder.fromPath(path)
                    .queryParam("tenantId", criteria.getTenantId());
            if (!blank(criteria.getCode())) {
                builder.queryParam("code", criteria.getCode().strip());
            }
            if (!blank(criteria.getName())) {
                builder.queryParam("name", criteria.getName().strip());
            }
            if (!blank(criteria.getStatus())) {
                builder.queryParam("status", criteria.getStatus().strip());
            }
            Object body = invoke(builder.build().encode().toUriString(), Map.of("RequestInfo", info));
            results.addAll(parseSearchResponse(body, criteria, type));
        }
        return results;
    }

    private Object invoke(String path, Object payload) {
        String uri = config.getFinanceHost().replaceAll("/+$", "") + "/" + path.replaceFirst("^/+", "");
        ResponseEntity<Object> response;
        try {
            response = client.postForResponse(new StringBuilder(uri), payload);
        } catch (RuntimeException ex) {
            log.error("Finance call failed for URI {}: {}", uri, ex.getMessage(), ex);
            throw unavailable("Failed to reach Finance service at " + uri + " - " + ex.getMessage());
        }
        if (!response.getStatusCode().is2xxSuccessful()) {
            String message = extractErrorMessage(response.getBody());
            log.warn("Finance service returned HTTP {} for {}: {}", response.getStatusCode().value(), uri, message);
            String code = response.getStatusCode().is4xxClientError() ? "FINANCE_ERROR" : "VC11";
            throw new CustomException(code,
                    blank(message)
                            ? "Finance service rejected the request (HTTP " + response.getStatusCode().value() + ")"
                            : message);
        }
        return response.getBody();
    }

    private List<VendorAdditionalDetails> parseSearchResponse(Object body, SearchCriteria criteria, String type) {
        JsonNode root = toJsonNode(body);
        List<VendorAdditionalDetails> result = new ArrayList<>();
        if (root.has("VendorAdditionalDetails") && root.get("VendorAdditionalDetails").isArray()) {
            for (JsonNode row : root.get("VendorAdditionalDetails")) {
                VendorAdditionalDetails v = mapper.convertValue(row, VendorAdditionalDetails.class);
                if (blank(v.getTenantId())) {
                    v.setTenantId(criteria.getTenantId());
                }
                if (blank(v.getVendorType())) {
                    v.setVendorType(type);
                }
                v.setIntegrationMode("FA");
                if (matches(criteria, v)) {
                    result.add(v);
                }
            }
            return result;
        }
        if (root.has("data") && root.get("data").isArray()) {
            for (JsonNode row : root.get("data")) {
                VendorAdditionalDetails v = mapEgfRow(row, criteria.getTenantId(), type);
                if (matches(criteria, v)) {
                    result.add(v);
                }
            }
            return result;
        }
        throw unavailable("Invalid search response from Finance service (expected data or VendorAdditionalDetails array)");
    }

    private JsonNode toJsonNode(Object body) {
        if (body == null) {
            throw unavailable("Empty response from Finance service");
        }
        if (body instanceof String text) {
            try {
                return mapper.readTree(text);
            } catch (Exception ex) {
                throw unavailable("Non-JSON response from Finance service: " + truncate(text));
            }
        }
        return mapper.valueToTree(body);
    }

    private VendorAdditionalDetails mapEgfRow(JsonNode row, String tenantId, String type) {
        var v = new VendorAdditionalDetails();
        v.setVendorAdditionalDetailsId(text(row, "id"));
        v.setTenantId(tenantId);
        v.setVendorType(type);
        v.setIntegrationMode("FA");
        v.setCode(text(row, "code"));
        v.setName(text(row, "name"));
        v.setBank(text(row, "bank"));
        v.setBankAccountNumber(text(row, "bankAccount"));
        v.setContactPerson(text(row, "contactPerson"));
        v.setCorrespondenceAddressLine1(text(row, "correspondenceAddress"));
        v.setPermanentAddressLine1(text(row, "paymentAddress"));
        v.setVendorEmail(text(row, "email"));
        v.setIfscCode(text(row, "ifscCode"));
        v.setVendorMobileNumber(text(row, "mobileNumber"));
        v.setNarration(text(row, "narration"));
        v.setPanNo(text(row, "panNumber"));
        v.setRegistrationNo(text(row, "registrationNumber"));
        v.setGstTinNo(text(row, "tinNumber"));
        String status = text(row, "status");
        v.setStatus(status);
        v.setActive("ACTIVE".equalsIgnoreCase(status));
        return v;
    }

    private boolean matches(SearchCriteria c, VendorAdditionalDetails v) {
        return (blank(c.getCode()) || (v.getCode() != null && c.getCode().strip().equalsIgnoreCase(v.getCode())))
                && (blank(c.getName()) || (v.getName() != null && v.getName().toLowerCase(Locale.ROOT)
                .contains(c.getName().strip().toLowerCase(Locale.ROOT))))
                && (blank(c.getStatus()) || (v.getStatus() != null && c.getStatus().strip().equalsIgnoreCase(v.getStatus())))
                && (blank(c.getVendorAdditionalDetailsId())
                || c.getVendorAdditionalDetailsId().equals(v.getVendorAdditionalDetailsId()));
    }

    private String text(JsonNode node, String field) {
        JsonNode value = node.path(field);
        if (value.isMissingNode() || value.isNull()) {
            return null;
        }
        String s = value.asText();
        return s.isBlank() ? null : s;
    }

    private String truncate(String text) {
        String trimmed = text.trim();
        return trimmed.length() > 300 ? trimmed.substring(0, 300) + "..." : trimmed;
    }

    private String extractErrorMessage(Object body) {
        if (body == null) {
            return null;
        }
        if (body instanceof String text) {
            String trimmed = text.trim();
            return trimmed.isEmpty() ? null : truncate(trimmed);
        }
        JsonNode node = mapper.valueToTree(body);
        JsonNode firstError = node.path("Errors").path(0).path("message");
        if (!firstError.isMissingNode() && !firstError.isNull() && !blank(firstError.asText())) {
            return firstError.asText();
        }
        JsonNode msg = node.path("message");
        if (!msg.isMissingNode() && !msg.isNull() && !blank(msg.asText())) {
            return msg.asText();
        }
        JsonNode err = node.path("error");
        return (!err.isMissingNode() && !err.isNull() && !blank(err.asText())) ? err.asText() : null;
    }
}
