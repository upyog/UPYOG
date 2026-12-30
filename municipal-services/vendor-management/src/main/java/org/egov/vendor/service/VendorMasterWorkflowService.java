package org.egov.vendor.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.egov.common.contract.request.RequestInfo;
import org.egov.tracer.model.CustomException;
import org.egov.vendor.config.VendorConfiguration;
import org.egov.vendor.repository.ServiceRequestRepository;
import org.egov.vendor.web.models.VendorMaster;
import org.springframework.stereotype.Service;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class VendorMasterWorkflowService {

    private final VendorConfiguration config;
    private final ServiceRequestRepository client;
    private final ObjectMapper mapper;

    public String start(RequestInfo info, VendorMaster v, String comment) {
        return invoke(info, v, "FORWARD_TO_APPROVER", comment, null);
    }

    public String transition(RequestInfo info, VendorMaster v, String action, String comment) {
        String uri = UriComponentsBuilder.fromUriString(endpoint().replace("_transition", "_search"))
                .queryParam("tenantId", v.getTenantId())
                .queryParam("businessIds", v.getReviewId())
                .queryParam("businessService", config.getWorkflowBusinessService())
                .build().encode().toUriString();
        JsonNode current = process(uri, Map.of("RequestInfo", info), v);
        String status = status(current);

        if ("APPROVED".equals(status) && "APPROVE".equals(action)
                && action.equals(current.path("action").asText())
                && info.getUserInfo().getUuid().equals(current.path("assigner").path("uuid").asText())) {
            return status;
        }
        if (!status.equals(v.getApprovalStatus())) {
            throw VendorMasterJournal.conflict("Workflow state changed. Refresh before continuing");
        }
        return invoke(info, v, action, comment, current.get("state"));
    }

    private String endpoint() {
        if (!config.isWorkflowEnabled() || VendorMasterRules.blank(config.getWorkflowHost())
                || VendorMasterRules.blank(config.getWorkflowTransitionPath())) {
            throw unavailable();
        }
        return config.getWorkflowHost().replaceAll("/+$", "") + "/"
                + config.getWorkflowTransitionPath().replaceFirst("^/+", "");
    }

    private String invoke(RequestInfo info, VendorMaster v, String action, String comment, JsonNode state) {
        Map<String, Object> entry = new LinkedHashMap<>();
        entry.put("tenantId", v.getTenantId());
        entry.put("businessService", config.getWorkflowBusinessService());
        entry.put("moduleName", config.getWorkflowModuleName());
        entry.put("businessId", v.getReviewId());
        entry.put("action", action);
        entry.put("comment", comment);
        if (state != null) {
            entry.put("state", state);
        }
        return status(process(endpoint(), Map.of("RequestInfo", info, "ProcessInstances", List.of(entry)), v));
    }

    private JsonNode process(String uri, Object body, VendorMaster v) {
        JsonNode response = mapper.valueToTree(client.fetchResult(new StringBuilder(uri), body));
        for (JsonNode item : response.path("ProcessInstances")) {
            if (v.getReviewId().equals(item.path("businessId").asText())
                    && v.getTenantId().equals(item.path("tenantId").asText())
                    && config.getWorkflowBusinessService().equals(item.path("businessService").asText())) {
                return item;
            }
        }
        throw unavailable();
    }

    private String status(JsonNode process) {
        JsonNode state = process.path("state");
        String status = state.path("applicationStatus").asText(null);
        if (VendorMasterRules.blank(status)) {
            status = state.path("state").asText(null);
        }
        if (VendorMasterRules.blank(status)) {
            throw unavailable();
        }
        return status;
    }

    private CustomException unavailable() {
        return new CustomException("VC11", "Missing or invalid workflow response");
    }
}
