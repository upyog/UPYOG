package org.egov.vendor.service;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import org.egov.common.contract.request.RequestInfo;
import org.egov.tracer.model.CustomException;
import org.egov.vendor.config.VendorConfiguration;
import org.egov.vendor.kafka.Producer;
import org.egov.vendor.repository.VendorMasterRepository;
import org.egov.vendor.utils.VendorMasterValidator;
import org.egov.vendor.web.models.VendorMaster;
import org.egov.vendor.web.models.VendorMasterRequest;
import org.egov.vendor.web.models.VendorMasterSearchCriteria;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

import static org.egov.vendor.service.VendorMasterAccess.ADMIN;
import static org.egov.vendor.service.VendorMasterAccess.APPROVER;
import static org.egov.vendor.service.VendorMasterAccess.MAKER;
import static org.egov.vendor.service.VendorMasterAccess.VIEWER;
import static org.egov.vendor.service.VendorMasterAccess.has;
import static org.egov.vendor.service.VendorMasterAccess.require;
import static org.egov.vendor.utils.VendorMasterValidator.FORWARD;
import static org.egov.vendor.utils.VendorMasterValidator.isBlank;

/**
 * Isolated Vendor Master v2 service: JdbcTemplate reads + Kafka/egov-persister writes.
 * Does not touch existing v1 APIs, models, or tables.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class VendorMasterService {

    private final VendorMasterRepository vendorJdbc;
    private final VendorMasterJournal journal;
    private final VendorMasterRules rules;
    private final VendorMasterValidator validator;
    private final VendorMasterEnrichmentService enrichment;
    private final VendorMasterWorkflowService workflow;
    private final VendorMasterIdGenService ids;
    private final VendorMasterFinanceService finance;
    private final VendorMasterUserService userService;
    private final Producer producer;
    private final VendorConfiguration config;

    public VendorMaster create(VendorMasterRequest request) {
        return write(request, true);
    }

    public VendorMaster update(VendorMasterRequest request) {
        return write(request, false);
    }

    public List<VendorMaster> search(VendorMasterSearchCriteria c, RequestInfo info) {
        JsonNode verifiedUser = userService.verify(info, c.getTenantId(), MAKER, APPROVER, ADMIN, VIEWER);
        boolean canViewSensitive = userService.hasRole(verifiedUser, c.getTenantId(), APPROVER, ADMIN);
        JsonNode masters = rules.masters(info, c.getTenantId());
        JsonNode policy = VendorMasterRules.policy(masters, c.getTenantId());
        String mode = resolveIntegrationMode(policy);
        if ("FA".equals(mode)) {
            return finance.search(info, c).stream()
                    .map(v -> enrichment.visible(v, canViewSensitive))
                    .toList();
        }
        return vendorJdbc.search(c).stream()
                .map(enrichment::snapshot)
                .map(v -> enrichment.visible(v, canViewSensitive))
                .toList();
    }

    public List<Map<String, Object>> history(VendorMasterSearchCriteria c, RequestInfo info) {
        JsonNode verifiedUser = userService.verify(info, c.getTenantId(), MAKER, APPROVER, ADMIN, VIEWER);
        boolean canViewSensitive = userService.hasRole(verifiedUser, c.getTenantId(), APPROVER, ADMIN);
        find(c.getTenantId(), c.getVendorMasterId());
        List<Map<String, Object>> events = journal.history(c.getTenantId(), c.getVendorMasterId());
        for (Map<String, Object> event : events) {
            event.put("snapshot", enrichment.visible(journal.read((String) event.get("snapshot")), canViewSensitive));
        }
        return events;
    }

    private VendorMaster write(VendorMasterRequest request, boolean create) {
        validator.validateRequestPresent(request);
        VendorMaster input = request.getVendorMaster();
        RequestInfo info = request.getRequestInfo();
        String tenant = input.getTenantId();
        String action = normalizeAction(request.getAction());
        boolean submit = FORWARD.equals(action) || "RESUBMIT".equals(action);

        enrichment.normalize(input);
        String[] initialRoles = create
                ? new String[]{MAKER}
                : (submit ? new String[]{MAKER, ADMIN} : new String[]{APPROVER});
        JsonNode verifiedUser = userService.verify(info, tenant, initialRoles);
        String actor = info.getUserInfo().getUuid();

        JsonNode masters = rules.masters(info, tenant);
        JsonNode policy = VendorMasterRules.policy(masters, tenant);
        String configuredMode = resolveIntegrationMode(policy);
        input.setIntegrationMode(configuredMode);

        if ("FA".equals(configuredMode)) {
            return handleFinanceDirect(request, create, masters, policy, verifiedUser);
        }

        validator.validateCreateAction(create, action);
        String requestKey = isBlank(request.getRequestId()) ? info.getMsgId() : request.getRequestId();
        validator.validateRequestKey(requestKey);

        input.setAuditDetails(null);
        String body = journal.encode(Arrays.asList(create, action, request.getComment(), input));
        VendorMaster previous = journal.replay(tenant, actor, requestKey, body);
        if (previous != null) {
            return enrichment.visible(previous, userService.hasRole(verifiedUser, tenant, APPROVER, ADMIN));
        }

        VendorMaster current = create ? null : find(tenant, input.getVendorMasterId());
        if (!create) {
            validator.validateRevision(input, current);
        }

        VendorMaster row = submit
                ? handleSubmit(request, current, actor, action, masters, policy, configuredMode, verifiedUser)
                : handleReview(request, current, actor, action);

        enrichment.enrichAudit(row, create, current, actor);
        VendorMaster result = enrichment.snapshot(row);
        result.setWarnings(row.getWarnings());
        request.setVendorMaster(row);
        request.setAction(action);
        request.setRequestId(requestKey);
        request.setPendingSnapshot(row.getPendingSnapshot());
        request.setActor(actor);
        request.setOccurredAt(System.currentTimeMillis());
        request.setSnapshot(journal.encode(result));
        request.setRequestBody(body);
        request.setSent(true);
        String topic = create ? config.getSaveVendorMasterTopic() : config.getUpdateVendorMasterTopic();
        producer.push(topic, result.getVendorMasterId(), request);
        return enrichment.visible(result, userService.hasRole(verifiedUser, tenant, APPROVER, ADMIN));
    }

    private VendorMaster handleFinanceDirect(VendorMasterRequest request,
                                             boolean create,
                                             JsonNode masters,
                                             JsonNode policy,
                                             JsonNode verifiedUser) {
        VendorMaster vendor = request.getVendorMaster();
        RequestInfo info = request.getRequestInfo();
        String tenant = vendor.getTenantId();
        if (create) {
            userService.requireRole(verifiedUser, tenant, MAKER);
        } else {
            userService.requireRole(verifiedUser, tenant, MAKER, ADMIN);
        }
        if (create && vendor.getStatus() != null && !"ACTIVE".equals(vendor.getStatus())) {
            userService.requireRole(verifiedUser, tenant, ADMIN);
        }
        String requestKey = isBlank(request.getRequestId()) ? info.getMsgId() : request.getRequestId();
        validator.validateRequestKey(requestKey);

        maybeGenerateCode(create, info, vendor, policy);
        VendorMasterValidator.validateVendor(vendor, masters, policy);
        vendor.setConfigurationVersion(policy.path("version").asText(null));
        enrichment.enrichPostValidation(vendor);
        finance.forward(info, vendor, create, requestKey, policy);
        return enrichment.visible(vendor, userService.hasRole(verifiedUser, tenant, APPROVER, ADMIN));
    }

    private VendorMaster handleSubmit(VendorMasterRequest request,
                                      VendorMaster old,
                                      String actor,
                                      String action,
                                      JsonNode masters,
                                      JsonNode policy,
                                      String configuredMode,
                                      JsonNode verifiedUser) {
        RequestInfo info = request.getRequestInfo();
        boolean first = old == null;
        boolean resubmit = "RESUBMIT".equals(action);

        validator.validateSubmitPreconditions(old, actor, resubmit);

        VendorMaster vendor = request.getVendorMaster();
        if (!first && !userService.hasRole(verifiedUser, vendor.getTenantId(), MAKER)) {
            vendor = enrichment.statusOnly(vendor, old, resubmit);
        }
        enrichment.normalize(vendor);
        vendor.setIntegrationMode(configuredMode);
        enrichment.prepareSubmissionMetadata(vendor, old, actor);

        if (first) {
            userService.requireRole(verifiedUser, vendor.getTenantId(), MAKER);
            enrichment.enrichCreateIdentity(vendor, actor);
        } else {
            validator.validateImmutability(old, vendor);
            if (!Objects.equals(old.getStatus(), vendor.getStatus())) {
                userService.requireRole(verifiedUser, vendor.getTenantId(), ADMIN);
            } else {
                userService.requireRole(verifiedUser, vendor.getTenantId(), MAKER, ADMIN);
            }
            enrichment.enrichUpdateState(vendor, old, resubmit);
        }
        if (first && vendor.getStatus() != null && !"ACTIVE".equals(vendor.getStatus())) {
            userService.requireRole(verifiedUser, vendor.getTenantId(), ADMIN);
        }

        maybeGenerateCode(first, info, vendor, policy);
        VendorMasterValidator.validateVendor(vendor, masters, policy);
        vendor.setConfigurationVersion(policy.path("version").asText(null));
        enrichment.enrichPostValidation(vendor);
        List<String> warnings = validator.validateIdentity(vendor, vendorJdbc, journal);

        String reviewId = resubmit ? old.getReviewId() : ids.applicationNumber(info, vendor.getTenantId());
        enrichment.enrichReviewMetadata(vendor, old, reviewId, first, resubmit);

        String approvalStatus = resubmit
                ? workflow.transition(info, vendor, action, request.getComment())
                : workflow.start(info, vendor, request.getComment());

        return enrichment.applySubmissionOutcome(vendor, old, first, actor, reviewId, approvalStatus, warnings);
    }

    private VendorMaster handleReview(VendorMasterRequest request,
                                      VendorMaster row,
                                      String actor,
                                      String action) {
        validator.validateReviewPreconditions(row, actor, action, request.getComment());
        RequestInfo info = request.getRequestInfo();
        VendorMaster candidate = row.getPendingSnapshot() == null
                ? enrichment.snapshot(row)
                : journal.read(row.getPendingSnapshot());

        if (!"SEND_BACK".equals(action)) {
            validator.validateIdentity(candidate, vendorJdbc, journal);
        }

        String state = workflow.transition(info, row, action, request.getComment());
        if ("APPROVED".equals(state)) {
            enrichment.applyApproval(row, candidate, state);
        }
        row.setApprovalStatus(state);
        return row;
    }

    private void maybeGenerateCode(boolean create, RequestInfo info, VendorMaster vendor, JsonNode policy) {
        if (create && "AUTO".equalsIgnoreCase(policy.path("codeMode").asText()) && isBlank(vendor.getCode())) {
            String idName = policy.path("codeIdName").asText(config.getCodeIdgenName());
            vendor.setCode(ids.generate(info, vendor.getTenantId(), idName));
        }
    }

    private VendorMaster find(String tenant, String id) {
        validator.validateVendorId(id);
        return vendorJdbc.findById(id).filter(v -> tenant.equals(v.getTenantId()))
                .orElseThrow(() -> new CustomException("VENDOR_NOT_FOUND", "Vendor not found"));
    }

    public static String resolveIntegrationMode(JsonNode policy) {
        String mode = policy == null ? null : policy.path("integrationMode").asText(null);
        if (isBlank(mode)) {
            throw new CustomException("MDMS", "integrationMode is not configured in VendorPolicy");
        }
        String normalized = mode.trim().toUpperCase(Locale.ROOT);
        if (!"FA".equals(normalized) && !"NON_FA".equals(normalized)) {
            throw new CustomException("VC02.IntegrationMode",
                    "Configured VendorPolicy integrationMode must be FA or NON_FA");
        }
        return normalized;
    }

    private static String normalizeAction(String rawAction) {
        String action = isBlank(rawAction) ? FORWARD : rawAction.trim().toUpperCase(Locale.ROOT);
        if ("REJECT".equals(action) || "RETURN".equals(action) || "SEND_BACK".equals(action)) {
            return "SEND_BACK";
        }
        return action;
    }
}
