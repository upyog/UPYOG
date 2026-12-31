package org.egov.dx.adapter.vendor.ifsc.impl;

import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.egov.dx.adapter.vendor.dto.VendorIfscResponse;
import org.egov.dx.adapter.vendor.ifsc.IfscGatewayAdapter;
import org.egov.dx.util.Configurations;
import org.egov.dx.util.IfscConstants;
import org.egov.dx.util.IfscUtils;
import org.egov.tracer.model.CustomException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.nio.charset.StandardCharsets;

/**
 * Production implementation of {@link IfscGatewayAdapter} connecting to the Razorpay / RBI IFSC API
 * ({@code https://ifsc.razorpay.com/{ifsc}}).
 *
 * @author UPYOG Team
 * @since 1.0.0
 */
@Component
@Slf4j
public class RazorpayIfscGatewayAdapter implements IfscGatewayAdapter {

    private final Configurations configurations;
    private final RestClient restClient;

    /**
     * Constructs the adapter and validates mandatory HTTP client and endpoint configuration eagerly.
     *
     * @param configurations centralized application configurations
     */
    @Autowired
    public RazorpayIfscGatewayAdapter(Configurations configurations) {
        this.configurations = configurations;

        if (configurations.getIfscVerificationConnectTimeout() == null) {
            throw new IllegalStateException(IfscConstants.MSG_CONNECT_TIMEOUT_MISSING);
        }
        if (configurations.getIfscVerificationReadTimeout() == null) {
            throw new IllegalStateException(IfscConstants.MSG_READ_TIMEOUT_MISSING);
        }
        if (StringUtils.isBlank(configurations.getIfscVerificationBaseUrl())) {
            throw new IllegalStateException(IfscConstants.MSG_BASE_URL_MISSING);
        }

        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(configurations.getIfscVerificationConnectTimeout());
        requestFactory.setReadTimeout(configurations.getIfscVerificationReadTimeout());

        this.restClient = RestClient.builder()
                .baseUrl(configurations.getIfscVerificationBaseUrl())
                .requestFactory(requestFactory)
                .defaultHeader(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE)
                .build();
    }

    /**
     * {@inheritDoc}
     *
     * <p>Executes an HTTP GET request against the configured IFSC directory endpoint, mapping
     * 404 responses to {@link IfscConstants#ERR_CODE_RECORD_NOT_FOUND} and other HTTP errors to
     * {@link IfscConstants#ERR_CODE_GATEWAY_ERROR}.</p>
     */
    @Override
    public VendorIfscResponse lookupIfsc(String ifsc) {
        String path = configurations.getIfscVerificationPath();
        if (StringUtils.isBlank(path)) {
            throw new CustomException(IfscConstants.ERR_CODE_INVALID_REQUEST, IfscConstants.MSG_PATH_MISSING);
        }

        String normalizedIfsc = IfscUtils.normalizeIfsc(ifsc);
        log.info("[LIVE-IFSC] Invoking IFSC lookup endpoint [{}{}] for IFSC: {}",
                configurations.getIfscVerificationBaseUrl(), path, normalizedIfsc);

        try {
            RestClient.RequestHeadersSpec<?> requestSpec = restClient.get()
                    .uri(uriBuilder -> path.contains(IfscConstants.PATH_PLACEHOLDER_IFSC)
                            ? uriBuilder.path(path).build(normalizedIfsc)
                            : uriBuilder.path(path).pathSegment(normalizedIfsc).build());

            if (StringUtils.isNotBlank(configurations.getIfscVerificationApiKey())) {
                requestSpec = requestSpec.header(
                        IfscConstants.HEADER_API_KEY,
                        configurations.getIfscVerificationApiKey().trim());
            }

            return requestSpec.exchange((clientRequest, clientResponse) -> {
                HttpStatusCode statusCode = clientResponse.getStatusCode();
                if (statusCode.value() == HttpStatus.NOT_FOUND.value()) {
                    log.info("[LIVE-IFSC] IFSC code not found at gateway: {}", normalizedIfsc);
                    return VendorIfscResponse.builder()
                            .ifsc(normalizedIfsc)
                            .errorCode(IfscConstants.ERR_CODE_RECORD_NOT_FOUND)
                            .errorMessage(IfscConstants.MSG_RECORD_NOT_FOUND)
                            .build();
                }
                if (statusCode.isError()) {
                    log.error("[LIVE-IFSC] Gateway returned HTTP error {} for IFSC {}", statusCode, normalizedIfsc);
                    if (log.isDebugEnabled()) {
                        String body = new String(clientResponse.getBody().readAllBytes(), StandardCharsets.UTF_8);
                        log.debug("[LIVE-IFSC] Gateway error payload for IFSC {}: {}", normalizedIfsc, body);
                    }
                    throw new CustomException(IfscConstants.ERR_CODE_GATEWAY_ERROR,
                            IfscConstants.MSG_GATEWAY_HTTP_ERROR_PREFIX + statusCode);
                }

                VendorIfscResponse body = clientResponse.bodyTo(VendorIfscResponse.class);
                if (body == null) {
                    throw new CustomException(IfscConstants.ERR_CODE_GATEWAY_ERROR, IfscConstants.MSG_GATEWAY_ERROR);
                }
                log.info("[LIVE-IFSC] Gateway returned bank details for IFSC: {}, bank: {}",
                        normalizedIfsc, body.getBank());
                return body;
            });
        } catch (CustomException ce) {
            throw ce;
        } catch (Exception ex) {
            log.error("[LIVE-IFSC] Unexpected transport exception for IFSC {}: {}", normalizedIfsc, ex.getMessage(), ex);
            throw new CustomException(IfscConstants.ERR_CODE_GATEWAY_ERROR,
                    IfscConstants.MSG_GATEWAY_ERROR);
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
        return IfscConstants.SOURCE_LIVE_RAZORPAY;
    }
}
