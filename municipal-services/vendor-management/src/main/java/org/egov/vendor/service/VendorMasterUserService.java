package org.egov.vendor.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.egov.common.contract.request.RequestInfo;
import org.egov.tracer.model.CustomException;
import org.egov.vendor.config.VendorConfiguration;
import org.egov.vendor.repository.ServiceRequestRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Set;

/** Verifies RequestInfo.userInfo.uuid, active flag, tenantId and roles directly against egov-user. */
@Slf4j
@Service
@RequiredArgsConstructor
public class VendorMasterUserService {

    private final VendorConfiguration config;
    private final ServiceRequestRepository client;
    private final ObjectMapper mapper;

    public JsonNode verify(RequestInfo info, String tenant, String... requiredRoles) {
        String uuid = VendorMasterAccess.require(info, tenant, requiredRoles);
        String uri = endpoint();

        Object raw;
        try {
            raw = client.fetchResult(new StringBuilder(uri), Map.of(
                    "RequestInfo", info,
                    "uuid", List.of(uuid)));
        } catch (RuntimeException ex) {
            log.error("User verification call failed for uuid {} at {}: {}", uuid, uri, ex.getMessage(), ex);
            throw new CustomException("VC11", "Unable to verify user with egov-user service");
        }
        if (raw == null) {
            throw new CustomException("VC11", "Empty response from egov-user service");
        }

        JsonNode users = mapper.valueToTree(raw).path("user");
        if (!users.isArray() || users.isEmpty()) {
            throw new CustomException("VENDOR_ACCESS_DENIED", "User not found for uuid: " + uuid);
        }

        JsonNode matched = null;
        for (JsonNode user : users) {
            if (uuid.equals(user.path("uuid").asText(null))) {
                matched = user;
                break;
            }
        }
        if (matched == null) {
            throw new CustomException("VENDOR_ACCESS_DENIED", "User not found for uuid: " + uuid);
        }
        if (!matched.path("active").asBoolean(false)) {
            throw new CustomException("VENDOR_ACCESS_DENIED", "User account is inactive");
        }
        String userTenant = matched.path("tenantId").asText(null);
        if (VendorMasterRules.blank(userTenant) || !tenant.equals(userTenant)) {
            throw new CustomException("VENDOR_ACCESS_DENIED", "User tenant mismatch");
        }

        requireRole(matched, tenant, requiredRoles);
        return matched;
    }

    public boolean hasRole(JsonNode verifiedUser, String tenant, String... requiredRoles) {
        if (verifiedUser == null) {
            return false;
        }
        Set<String> allowed = Set.of(requiredRoles);
        for (JsonNode role : verifiedUser.path("roles")) {
            String code = role.path("code").asText(null);
            String roleTenant = role.path("tenantId").asText(null);
            if (!VendorMasterRules.blank(code) && allowed.contains(code)
                    && !VendorMasterRules.blank(roleTenant) && tenant.equals(roleTenant)) {
                return true;
            }
        }
        return false;
    }

    public void requireRole(JsonNode verifiedUser, String tenant, String... requiredRoles) {
        if (!hasRole(verifiedUser, tenant, requiredRoles)) {
            throw new CustomException("VENDOR_ACCESS_DENIED", "User does not have required vendor role");
        }
    }

    private String endpoint() {
        if (VendorMasterRules.blank(config.getUserHost()) || VendorMasterRules.blank(config.getUserSearchEndpoint())) {
            throw new CustomException("VC11", "egov-user host or search path is not configured");
        }
        return config.getUserHost().replaceAll("/+$", "") + "/"
                + config.getUserSearchEndpoint().replaceFirst("^/+", "");
    }
}
