package org.egov.vendor.repository;

import digit.models.coremodels.IdGenerationResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.egov.common.contract.request.RequestInfo;
import org.egov.tracer.model.ServiceCallException;
import org.egov.vendor.config.VendorConfiguration;
import org.springframework.stereotype.Repository;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.client.RestTemplate;

import java.util.List;
import java.util.Map;

@Slf4j
@Repository
@RequiredArgsConstructor
public class IdGenRepository {

    private final RestTemplate restTemplate;

    private final VendorConfiguration config;

    public IdGenerationResponse getId(RequestInfo info, String tenant, String name, int count) {
        String uri = config.getIdGenHost() + config.getIdGenPath();
        var entry = Map.of("idName", name, "tenantId", tenant, "count", count);
        var body = Map.of("RequestInfo", info, "idRequests", List.of(entry));
        try {
            return restTemplate.postForObject(uri, body, IdGenerationResponse.class);
        } catch (RestClientResponseException ex) {
            String responseBody = ex.getResponseBodyAsString();
            log.error("IDGen service returned HTTP {} for {} ({}): {}", ex.getStatusCode().value(), name, uri, responseBody);
            String message = (responseBody == null || responseBody.isBlank())
                    ? "IDGen service error (HTTP " + ex.getStatusCode().value() + ") for " + name
                    : responseBody;
            throw new ServiceCallException(message);
        } catch (RestClientException ex) {
            log.error("IDGen service call failed for {} ({}): {}", name, uri, ex.getMessage(), ex);
            throw new ServiceCallException("IDGen service unavailable for " + name + ": " + ex.getMessage());
        }
    }

}
