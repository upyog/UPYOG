package org.egov.vendor.service.v2;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.egov.common.contract.request.RequestInfo;
import org.egov.tracer.model.CustomException;
import org.egov.vendor.config.VendorMasterConfig;
import org.egov.vendor.utils.MdmsUtil;
import org.egov.vendor.utils.VendorMasterValidator;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Component
@RequiredArgsConstructor
public class VendorMasterRules {

    private record CacheEntry(JsonNode data, long expiresAt) {
        boolean isValid(long now) {
            return now < expiresAt;
        }
    }

    private final Map<String, CacheEntry> cache = new ConcurrentHashMap<>();
    private final MdmsUtil mdms;
    private final VendorMasterConfig config;
    private final ObjectMapper mapper;


    @EventListener(ApplicationReadyEvent.class)
    public void warmUp() {
        String tenant = config.getMdmsWarmupTenant();
        if (config.getMdmsCacheTtlSeconds() <= 0 || blank(tenant)) {
            return;
        }
        try {
            masters(new RequestInfo(), tenant);
            log.info("Warmed up {} MDMS cache for tenant {}", config.getMdmsModuleName(), tenant);
        } catch (RuntimeException ex) {
            log.warn("MDMS warm-up skipped for tenant {} (will fetch on first request): {}",
                    tenant, ex.getMessage());
        }
    }

    public JsonNode masters(RequestInfo info, String tenant) {
        long ttlMillis = config.getMdmsCacheTtlSeconds() * 1000L;
        long now = System.currentTimeMillis();
        if (ttlMillis > 0 && tenant != null) {
            CacheEntry cached = cache.get(tenant);
            if (cached != null && cached.isValid(now)) {
                return cached.data();
            }
        }

        Object response = mdms.mDMSCallForVendorMaster(info, tenant, config.getMdmsModuleName());
        if (response == null) {
            throw new CustomException("VC11", "Empty response from MDMS for " + config.getMdmsModuleName());
        }
        JsonNode data = mapper.valueToTree(response).path("MdmsRes").path(config.getMdmsModuleName());
        if (data.isMissingNode() || data.isNull() || data.isEmpty()) {
            throw new CustomException("VC11", "Missing MDMS data for module " + config.getMdmsModuleName());
        }
        if (ttlMillis > 0 && tenant != null) {
            cache.put(tenant, new CacheEntry(data, now + ttlMillis));
        }
        return data;
    }

    public static JsonNode policy(JsonNode masters, String tenant) {
        JsonNode fallback = null;
        for (JsonNode entry : masters.path("VendorPolicy")) {
            if (!entry.path("active").asBoolean()) {
                continue;
            }
            String scope = entry.path("tenantId").asText();
            if (scope.equals(tenant)) {
                return entry;
            }
            if (tenant != null && scope.equals(tenant.split("\\.")[0])) {
                fallback = entry;
            }
        }
        if (fallback == null) {
            throw new CustomException("MDMS", "No active VendorPolicy for tenant");
        }
        return fallback;
    }

    public static boolean blank(String s) {
        return VendorMasterValidator.isBlank(s);
    }
}
