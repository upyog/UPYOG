package org.egov.vendor.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.Column;
import lombok.RequiredArgsConstructor;
import org.egov.common.contract.request.RequestInfo;
import org.egov.tracer.model.CustomException;
import org.egov.vendor.utils.MdmsUtil;
import org.egov.vendor.utils.VendorConstants;
import org.egov.vendor.utils.VendorValidator;
import org.egov.vendor.web.models.VendorAdditionalDetails;
import org.springframework.beans.BeanWrapperImpl;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Locale;
import java.util.Set;

/** MDMS loader and compatibility facade delegating rules to VendorValidator. */
@Component
@RequiredArgsConstructor
public class VendorRules {
    private final MdmsUtil mdms;
    private final ObjectMapper mapper;
    private static final Set<String> UPPER = Set.of("code","vendorType","entityType","status","integrationMode","gstTinNo",
            "panNo","ifscCode","epfNo","esiNo","registrationNo");

    static final List<String> REQUIRED_FIELDS = VendorValidator.REQUIRED_FIELDS;

    public JsonNode masters(RequestInfo info, String tenant) {
        return mapper.valueToTree(mdms.mDMSCall(info, tenant)).path("MdmsRes").path(VendorConstants.VENDOR_MANAGEMENT_MODULE);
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

    static boolean blank(String s) {
        return VendorValidator.isBlank(s);
    }

    static void normalize(VendorAdditionalDetails v) {
        if (blank(v.getEntityType())) v.setEntityType("FIRM");
        var fields = new BeanWrapperImpl(v);
        for (var f : VendorAdditionalDetails.class.getDeclaredFields()) {
            if (f.getType() != String.class || !f.isAnnotationPresent(Column.class)) continue;
            String name = f.getName();
            String value = (String) fields.getPropertyValue(name);
            if (value != null) {
                value = value.strip();
                if (UPPER.contains(name)) value = value.toUpperCase(Locale.ROOT);
                fields.setPropertyValue(name, value.isEmpty() ? null : value);
            }
        }
    }

    static void validate(VendorAdditionalDetails v, JsonNode masters, JsonNode policy) {
        VendorValidator.validateVendor(v, masters, policy);
        v.setActive("ACTIVE".equals(v.getStatus()));
        if (policy != null && policy.hasNonNull("version")) {
            v.setConfigurationVersion(policy.get("version").asText());
        }
    }
}