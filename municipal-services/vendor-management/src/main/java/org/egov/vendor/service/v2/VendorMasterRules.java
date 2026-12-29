package org.egov.vendor.service.v2;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.egov.common.contract.request.RequestInfo;
import org.egov.tracer.model.CustomException;
import org.egov.vendor.config.VendorMasterConfig;
import org.egov.vendor.utils.MdmsUtil;
import org.egov.vendor.utils.VendorMasterValidator;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class VendorMasterRules {

    private final MdmsUtil mdms;
    private final VendorMasterConfig config;
    private final ObjectMapper mapper;

    public JsonNode masters(RequestInfo info, String tenant) {
        return mapper.valueToTree(mdms.mDMSCallForVendorMaster(info, tenant, config.getMdmsModuleName()))
                .path("MdmsRes")
                .path(config.getMdmsModuleName());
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
