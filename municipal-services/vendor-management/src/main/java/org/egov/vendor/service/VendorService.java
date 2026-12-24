package org.egov.vendor.service;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.egov.common.contract.request.RequestInfo;
import org.egov.tracer.model.CustomException;
import org.egov.vendor.repository.VendorAdditionalDetailsRepository;
import org.egov.vendor.repository.dto.VendorDetailsDTO;
import org.egov.vendor.utils.VendorValidator;
import org.egov.vendor.web.models.SearchCriteria;
import org.egov.vendor.web.models.VendorAdditionalDetails;
import org.egov.vendor.web.models.VendorAdditionalDetailsRequest;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import static org.egov.vendor.service.VendorAccess.ADMIN;
import static org.egov.vendor.service.VendorAccess.APPROVER;
import static org.egov.vendor.service.VendorAccess.MAKER;
import static org.egov.vendor.service.VendorAccess.VIEWER;
import static org.egov.vendor.service.VendorAccess.has;
import static org.egov.vendor.service.VendorAccess.require;
import static org.egov.vendor.specifications.VendorSpecifications.hasApprovalStatus;
import static org.egov.vendor.specifications.VendorSpecifications.hasCode;
import static org.egov.vendor.specifications.VendorSpecifications.hasName;
import static org.egov.vendor.specifications.VendorSpecifications.hasRegistrationNo;
import static org.egov.vendor.specifications.VendorSpecifications.hasStatus;
import static org.egov.vendor.specifications.VendorSpecifications.hasTenantId;
import static org.egov.vendor.specifications.VendorSpecifications.hasVendorAdditionalDetailsId;
import static org.egov.vendor.specifications.VendorSpecifications.hasVendorId;
import static org.egov.vendor.specifications.VendorSpecifications.hasVendorType;
import static org.egov.vendor.utils.VendorValidator.FORWARD;
import static org.egov.vendor.utils.VendorValidator.isBlank;

/**
 * Orchestrates vendor create, update (submit/resubmit/review) and search flows.
 * Write order: authorize -> idempotency -> validate -> enrich -> workflow/finance -> persist & journal -> redact.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class VendorService {

    private final VendorAdditionalDetailsRepository vendors;
    private final VendorJournal journal;
    private final EntityManager entityManager;
    private final VendorRules rules;
    private final VendorValidator validator;
    private final VendorEnrichmentService enrichment;
    private final VendorWorkflowService workflow;
    private final EnrichmentService ids;
    private final FinanceVendorService finance;

    public VendorAdditionalDetails saveVendor(VendorAdditionalDetailsRequest request) {
        return write(request, true);
    }

    public VendorAdditionalDetails updateVendor(VendorAdditionalDetailsRequest request) {
        return write(request, false);
    }

    public List<VendorAdditionalDetails> searchVendors(SearchCriteria c, RequestInfo info) {
        require(info, c.getTenantId(), MAKER, APPROVER, ADMIN, VIEWER);
        if ("FA".equalsIgnoreCase(c.getIntegrationMode())) {
            return finance.search(info, c).stream()
                    .map(v -> enrichment.visible(v, info))
                    .toList();
        }
        return list(c, info);
    }

    public List<Map<String, Object>> history(SearchCriteria c, RequestInfo info) {
        require(info, c.getTenantId(), MAKER, APPROVER, ADMIN, VIEWER);
        find(c.getTenantId(), c.getVendorAdditionalDetailsId());
        var events = journal.history(c.getTenantId(), c.getVendorAdditionalDetailsId());
        for (var event : events) {
            event.put("snapshot", enrichment.visible(journal.read((String) event.get("snapshot")), info));
        }
        return events;
    }

    public List<VendorDetailsDTO> searchVendorsAndDetails(SearchCriteria c, RequestInfo info) {
        require(info, c.getTenantId(), MAKER, APPROVER, ADMIN, VIEWER);
        validator.validateVendorLinkId(c.getVendorId());
        return vendors.findVendorAndAdditionalDetailsJPQL(c.getTenantId(), c.getVendorId()).stream()
                .map(d -> new VendorDetailsDTO(d.getVendor(),
                        enrichment.visible(enrichment.snapshot(d.getVendorAdditionalDetails()), info)))
                .toList();
    }

    static void compare(VendorAdditionalDetails v, VendorAdditionalDetails other, Set<String> warnings) {
        VendorValidator.compare(v, other, warnings);
    }

    private VendorAdditionalDetails write(VendorAdditionalDetailsRequest request, boolean create) {
        validator.validateRequestPresent(request);
        var input = request.getVendorAdditionalDetails();
        var info = request.getRequestInfo();
        String tenant = input.getTenantId();
        String action = normalizeAction(request.getAction());
        boolean submit = FORWARD.equals(action) || "RESUBMIT".equals(action);

        enrichment.normalize(input);
        if ("FA".equalsIgnoreCase(input.getIntegrationMode())) {
            return handleFinanceDirect(request, create);
        }

        validator.validateCreateAction(create, action);
        String actor = submit ? require(info, tenant, MAKER, ADMIN) : require(info, tenant, APPROVER);
        String requestKey = isBlank(request.getRequestId()) ? info.getMsgId() : request.getRequestId();
        validator.validateRequestKey(requestKey);

        input.setAuditDetails(null);
        String body = journal.encode(Arrays.asList(create, action, request.getComment(), input));
        journal.lock(tenant);
        var previous = journal.replay(tenant, actor, requestKey, body);
        if (previous != null) {
            return enrichment.visible(previous, info);
        }

        var masters = submit ? rules.masters(info, tenant) : null;
        var current = create ? null : find(tenant, input.getVendorAdditionalDetailsId());
        if (!create) {
            validator.validateRevision(input, current);
        }

        VendorAdditionalDetails row = submit
                ? handleSubmit(request, current, actor, action, masters)
                : handleReview(request, current, actor, action);

        enrichment.enrichAudit(row, create, current, actor);
        var saved = vendors.saveAndFlush(row);
        var result = enrichment.snapshot(saved);
        result.setWarnings(row.getWarnings());
        journal.record(result, actor, requestKey, action, request.getComment(), body);
        return enrichment.visible(result, info);
    }

    private VendorAdditionalDetails handleFinanceDirect(VendorAdditionalDetailsRequest request, boolean create) {
        var vendor = request.getVendorAdditionalDetails();
        var info = request.getRequestInfo();
        String tenant = vendor.getTenantId();
        if (create) {
            require(info, tenant, MAKER);
        } else {
            require(info, tenant, MAKER, ADMIN);
        }
        if (create && vendor.getStatus() != null && !"ACTIVE".equals(vendor.getStatus())) {
            require(info, tenant, ADMIN);
        }
        String requestKey = isBlank(request.getRequestId()) ? info.getMsgId() : request.getRequestId();
        validator.validateRequestKey(requestKey);

        var masters = rules.masters(info, tenant);
        var policy = VendorRules.policy(masters, tenant);
        maybeGenerateCode(create, info, vendor, policy);
        VendorValidator.validateVendor(vendor, masters, policy);
        vendor.setConfigurationVersion(policy.path("version").asText(null));
        enrichment.enrichPostValidation(vendor);
        finance.forward(info, vendor, create, requestKey);
        return enrichment.visible(vendor, info);
    }

    private VendorAdditionalDetails handleSubmit(VendorAdditionalDetailsRequest request,
                                                 VendorAdditionalDetails old,
                                                 String actor,
                                                 String action,
                                                 JsonNode masters) {
        var info = request.getRequestInfo();
        boolean first = old == null;
        boolean resubmit = "RESUBMIT".equals(action);

        validator.validateSubmitPreconditions(old, actor, resubmit);

        var vendor = request.getVendorAdditionalDetails();
        if (!first && !has(info, MAKER)) {
            vendor = enrichment.statusOnly(vendor, old, resubmit);
        }
        enrichment.normalize(vendor);
        enrichment.prepareSubmissionMetadata(vendor, old, actor);

        if (first) {
            require(info, vendor.getTenantId(), MAKER);
            enrichment.enrichCreateIdentity(vendor, actor);
        } else {
            validator.validateImmutability(old, vendor);
            if (!Objects.equals(old.getStatus(), vendor.getStatus())) {
                require(info, vendor.getTenantId(), ADMIN);
            } else {
                require(info, vendor.getTenantId(), MAKER, ADMIN);
            }
            enrichment.enrichUpdateState(vendor, old, resubmit);
        }
        if (first && vendor.getStatus() != null && !"ACTIVE".equals(vendor.getStatus())) {
            require(info, vendor.getTenantId(), ADMIN);
        }

        var policy = VendorRules.policy(masters, vendor.getTenantId());
        maybeGenerateCode(first, info, vendor, policy);
        VendorValidator.validateVendor(vendor, masters, policy);
        vendor.setConfigurationVersion(policy.path("version").asText(null));
        enrichment.enrichPostValidation(vendor);
        var warnings = validator.validateIdentity(vendor, vendors, journal);

        String reviewId = resubmit ? old.getReviewId() : ids.applicationNumber(info, vendor.getTenantId());
        enrichment.enrichReviewMetadata(vendor, old, reviewId, first, resubmit);

        String approvalStatus = resubmit
                ? workflow.transition(info, vendor, action, request.getComment())
                : workflow.start(info, vendor, request.getComment());

        return enrichment.applySubmissionOutcome(vendor, old, first, actor, reviewId, approvalStatus, warnings);
    }

    private VendorAdditionalDetails handleReview(VendorAdditionalDetailsRequest request,
                                                 VendorAdditionalDetails row,
                                                 String actor,
                                                 String action) {
        validator.validateReviewPreconditions(row, actor, action, request.getComment());
        var info = request.getRequestInfo();
        var candidate = row.getPendingSnapshot() == null
                ? enrichment.snapshot(row)
                : journal.read(row.getPendingSnapshot());

        if (!"SEND_BACK".equals(action)) {
            validator.validateIdentity(candidate, vendors, journal);
        }

        String state = workflow.transition(info, row, action, request.getComment());
        if ("APPROVED".equals(state)) {
            enrichment.applyApproval(row, candidate, state);
        }
        row.setApprovalStatus(state);
        return row;
    }

    private void maybeGenerateCode(boolean create, RequestInfo info, VendorAdditionalDetails vendor, JsonNode policy) {
        if (create && "AUTO".equalsIgnoreCase(policy.path("codeMode").asText()) && isBlank(vendor.getCode())) {
            String idName = policy.path("codeIdName").asText("works.vendor.code");
            vendor.setCode(ids.generate(info, vendor.getTenantId(), idName));
        }
    }

    private VendorAdditionalDetails find(String tenant, String id) {
        validator.validateVendorId(id);
        return vendors.findById(id).filter(v -> tenant.equals(v.getTenantId()))
                .orElseThrow(() -> new CustomException("VENDOR_NOT_FOUND", "Vendor not found"));
    }

    private List<VendorAdditionalDetails> list(SearchCriteria c, RequestInfo info) {
        Specification<VendorAdditionalDetails> spec = hasTenantId(c.getTenantId())
                .and(hasVendorAdditionalDetailsId(c.getVendorAdditionalDetailsId()))
                .and(hasVendorId(c.getVendorId()))
                .and(hasRegistrationNo(c.getRegistrationNo()))
                .and(hasVendorType(c.getVendorType()))
                .and(hasCode(isBlank(c.getCode()) ? null : c.getCode().strip()))
                .and(hasName(isBlank(c.getName()) ? null : c.getName().strip()))
                .and(hasStatus(c.getStatus()))
                .and(hasApprovalStatus(c.getApprovalStatus()));
        int offset = c.getOffset() == null ? 0 : Math.max(c.getOffset(), 0);
        int limit = c.getLimit() == null ? Integer.MAX_VALUE : Math.max(c.getLimit(), 1);
        var builder = entityManager.getCriteriaBuilder();
        var query = builder.createQuery(VendorAdditionalDetails.class);
        var root = query.from(VendorAdditionalDetails.class);
        query.select(root).where(spec.toPredicate(root, query, builder)).orderBy(builder.asc(root.get("code")));
        return entityManager.createQuery(query).setFirstResult(offset).setMaxResults(limit)
                .getResultList().stream()
                .map(enrichment::snapshot)
                .map(v -> enrichment.visible(v, info))
                .toList();
    }

    private static String normalizeAction(String rawAction) {
        String action = isBlank(rawAction) ? FORWARD : rawAction.trim().toUpperCase(Locale.ROOT);
        if ("REJECT".equals(action) || "RETURN".equals(action) || "SEND_BACK".equals(action)) {
            return "SEND_BACK";
        }
        return action;
    }
}
