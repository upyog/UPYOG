package org.egov.dx.adapter.vendor.voterid.impl;

import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.egov.dx.adapter.vendor.dto.VendorVoterIdVerificationRequest;
import org.egov.dx.adapter.vendor.dto.VendorVoterIdVerificationResponse;
import org.egov.dx.adapter.vendor.voterid.VoterIdGatewayAdapter;
import org.egov.dx.util.Configurations;
import org.egov.dx.util.VoterIdConstants;
import org.egov.dx.util.VoterIdUtils;
import org.egov.tracer.model.CustomException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.nio.charset.StandardCharsets;

/**
 * {@link VoterIdGatewayAdapter} implementation connecting to the external
 * Voter ID (EPIC) verification gateway API (currently targeting the third-party
 * sandbox KYC aggregator at {@code https://api.sandbox.co.in/}).
 *
 * <p>Activated when {@code voterid.verification.mock.enabled=false}.</p>
 *
 * <p><strong>TODO(prod-readiness):</strong> replace the default base URL
 * ({@code voterid.verification.base.url}) with the approved production Voter ID endpoint,
 * and align the class and source naming (currently {@code LIVE_ECI}) with the actual provider.</p>
 *
 * @author UPYOG Team
 * @since 1.0.0
 */
@Component
@ConditionalOnProperty(name = "voterid.verification.mock.enabled", havingValue = "false")
@Slf4j
public class EciVoterIdGatewayAdapter implements VoterIdGatewayAdapter {

    private final Configurations configurations;
    private final RestClient restClient;

    /**
     * Constructs the adapter and validates mandatory HTTP client and endpoint configuration eagerly.
     *
     * @param configurations centralized application configurations
     */
    @Autowired
    public EciVoterIdGatewayAdapter(Configurations configurations) {
        this.configurations = configurations;

        if (configurations.getVoterIdVerificationConnectTimeout() == null) {
            throw new IllegalStateException(VoterIdConstants.MSG_CONNECT_TIMEOUT_MISSING);
        }
        if (configurations.getVoterIdVerificationReadTimeout() == null) {
            throw new IllegalStateException(VoterIdConstants.MSG_READ_TIMEOUT_MISSING);
        }
        if (StringUtils.isBlank(configurations.getVoterIdVerificationBaseUrl())) {
            throw new IllegalStateException(VoterIdConstants.MSG_BASE_URL_MISSING);
        }

        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(configurations.getVoterIdVerificationConnectTimeout());
        requestFactory.setReadTimeout(configurations.getVoterIdVerificationReadTimeout());

        this.restClient = RestClient.builder()
                .baseUrl(configurations.getVoterIdVerificationBaseUrl())
                .requestFactory(requestFactory)
                .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .defaultHeader(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE)
                .build();
    }

    /**
     * {@inheritDoc}
     *
     * <p>Dispatches a JSON POST request to the configured Voter ID verification path authenticated
     * with API key headers and maps the upstream response or error payload.</p>
     */
    @Override
    public VendorVoterIdVerificationResponse verifyVoterId(VendorVoterIdVerificationRequest request) {
        String path = configurations.getVoterIdVerificationPath();
        if (StringUtils.isBlank(path)) {
            throw new CustomException(VoterIdConstants.ERR_CODE_INVALID_REQUEST, VoterIdConstants.MSG_PATH_MISSING);
        }
        if (StringUtils.isBlank(configurations.getVoterIdVerificationApiKey())) {
            throw new CustomException(VoterIdConstants.ERR_CODE_INVALID_REQUEST, VoterIdConstants.MSG_API_KEY_MISSING);
        }

        String epicNumber = request != null ? VoterIdUtils.normalizeVoterId(request.getEpicNumber()) : null;
        String maskedEpic = VoterIdUtils.maskVoterId(epicNumber);

        log.info("[LIVE-VOTERID] Invoking Voter ID verification endpoint [{}{}] for masked EPIC: {}",
                configurations.getVoterIdVerificationBaseUrl(), path, maskedEpic);

        try {
            RestClient.RequestBodySpec requestSpec = restClient.post()
                    .uri(path)
                    .header(VoterIdConstants.HEADER_API_KEY, configurations.getVoterIdVerificationApiKey().trim());

            if (StringUtils.isNotBlank(configurations.getVoterIdVerificationApiSecret())) {
                requestSpec = requestSpec.header(
                        VoterIdConstants.HEADER_API_SECRET,
                        configurations.getVoterIdVerificationApiSecret().trim());
            }

            VendorVoterIdVerificationResponse response = requestSpec
                    .body(request)
                    .retrieve()
                    .onStatus(HttpStatusCode::isError, (clientRequest, clientResponse) -> {
                        log.error("[LIVE-VOTERID] Gateway returned HTTP error {} for masked EPIC {}",
                                clientResponse.getStatusCode(), maskedEpic);
                        if (log.isDebugEnabled()) {
                            String responseBody = new String(clientResponse.getBody().readAllBytes(), StandardCharsets.UTF_8);
                            log.debug("[LIVE-VOTERID] Gateway error payload for masked EPIC {}: {}", maskedEpic, responseBody);
                        }
                        throw new CustomException(VoterIdConstants.ERR_CODE_GATEWAY_ERROR,
                                VoterIdConstants.MSG_GATEWAY_HTTP_ERROR_PREFIX + clientResponse.getStatusCode());
                    })
                    .body(VendorVoterIdVerificationResponse.class);

            if (response == null) {
                log.error("[LIVE-VOTERID] Empty response body from gateway for masked EPIC: {}", maskedEpic);
                throw new CustomException(VoterIdConstants.ERR_CODE_GATEWAY_ERROR, VoterIdConstants.MSG_GATEWAY_ERROR);
            }

            log.info("[LIVE-VOTERID] Gateway processed masked EPIC: {}, status: {}",
                    maskedEpic, response.getStatusCode());
            return response;

        } catch (CustomException ce) {
            throw ce;
        } catch (Exception ex) {
            log.error("[LIVE-VOTERID] Unexpected transport exception for masked EPIC {}: {}", maskedEpic, ex.getMessage(), ex);
            throw new CustomException(VoterIdConstants.ERR_CODE_GATEWAY_ERROR,
                    VoterIdConstants.MSG_GATEWAY_ERROR);
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean isMock() {
        return false;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String source() {
        return VoterIdConstants.SOURCE_LIVE_ECI;
    }
}
