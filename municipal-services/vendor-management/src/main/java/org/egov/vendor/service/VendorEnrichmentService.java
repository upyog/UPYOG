package org.egov.vendor.service;

import jakarta.persistence.Column;
import lombok.RequiredArgsConstructor;
import org.egov.common.contract.request.RequestInfo;
import org.egov.vendor.utils.VendorUtil;
import org.egov.vendor.web.models.VendorAdditionalDetails;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.BeanWrapperImpl;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

import static org.egov.vendor.service.VendorAccess.ADMIN;
import static org.egov.vendor.service.VendorAccess.APPROVER;
import static org.egov.vendor.service.VendorAccess.has;
import static org.egov.vendor.service.VendorAccess.redact;
import static org.egov.vendor.service.VendorRules.blank;

@Service
@RequiredArgsConstructor
public class VendorEnrichmentService {

    private static final Set<String> UPPER = Set.of(
            "code", "vendorType", "entityType", "status", "integrationMode",
            "gstTinNo", "panNo", "ifscCode", "epfNo", "esiNo", "registrationNo");

    private static final List<String> MASKED_FIELDS = List.of(
            "bank", "bankAccountNumber", "ifscCode", "gstTinNo", "panNo");

    private final VendorUtil audit;
    private final VendorJournal journal;

    public void normalize(VendorAdditionalDetails v) {
        if (blank(v.getEntityType())) {
            v.setEntityType("FIRM");
        }
        var fields = new BeanWrapperImpl(v);
        for (var field : VendorAdditionalDetails.class.getDeclaredFields()) {
            if (field.getType() != String.class || !field.isAnnotationPresent(Column.class)) {
                continue;
            }
            String name = field.getName();
            String value = (String) fields.getPropertyValue(name);
            if (value != null) {
                value = value.strip();
                if (UPPER.contains(name)) {
                    value = value.toUpperCase(Locale.ROOT);
                }
                fields.setPropertyValue(name, value.isEmpty() ? null : value);
            }
        }
    }

    public VendorAdditionalDetails statusOnly(VendorAdditionalDetails input, VendorAdditionalDetails old, boolean resubmit) {
        var copy = resubmit && old.getPendingSnapshot() != null
                ? journal.read(old.getPendingSnapshot())
                : snapshot(old);
        copy.setStatus(input.getStatus());
        copy.setBlacklistOrderReference(input.getBlacklistOrderReference());
        copy.setBlacklistReason(input.getBlacklistReason());
        return copy;
    }

    public void prepareSubmissionMetadata(VendorAdditionalDetails v, VendorAdditionalDetails old, String actor) {
        boolean first = old == null;
        v.setProposed(null);
        v.setWarnings(null);
        v.setPendingSnapshot(null);
        v.setPublished(false);
        v.setSubmittedBy(actor);
        v.setRevision(first ? 1L : old.getRevision() + 1);
    }

    public void enrichCreateIdentity(VendorAdditionalDetails v, String actor) {
        v.setVendorAdditionalDetailsId(UUID.randomUUID().toString());
        v.setPreviousName(null);
        v.setAuditDetails(audit.getAuditDetails(actor, true));
    }

    public void enrichUpdateState(VendorAdditionalDetails v, VendorAdditionalDetails old, boolean resubmit) {
        var base = resubmit && old.getPendingSnapshot() != null ? journal.read(old.getPendingSnapshot()) : old;
        restoreMasked(v, base);
        v.setAuditDetails(old.getAuditDetails());
        v.setPreviousName(old.isPublished() && !Objects.equals(old.getName(), v.getName())
                ? old.getName()
                : old.getPreviousName());
    }

    public void enrichPostValidation(VendorAdditionalDetails v) {
        v.setActive("ACTIVE".equals(v.getStatus()));
        if (!"BLACKLISTED_DEBARRED".equals(v.getStatus())) {
            v.setBlacklistReason(null);
            v.setBlacklistOrderReference(null);
        }
    }

    public void enrichReviewMetadata(VendorAdditionalDetails v, VendorAdditionalDetails old,
                                     String reviewId, boolean first, boolean resubmit) {
        v.setReviewId(reviewId);
        v.setApplicationNumber(first ? reviewId : old.getApplicationNumber());
        if (resubmit) {
            v.setApprovalStatus(old.getApprovalStatus());
        }
    }

    public VendorAdditionalDetails applySubmissionOutcome(VendorAdditionalDetails v, VendorAdditionalDetails old,
                                                          boolean first, String actor, String reviewId,
                                                          String approvalStatus, List<String> warnings) {
        v.setApprovalStatus(approvalStatus);
        var row = first ? v : old;
        if (!first) {
            row.setSubmittedBy(actor);
            row.setReviewId(reviewId);
            row.setApprovalStatus(approvalStatus);
            row.setPendingSnapshot(journal.encode(v));
        }
        row.setWarnings(warnings);
        return row;
    }

    public void applyApproval(VendorAdditionalDetails row, VendorAdditionalDetails candidate, String approvalStatus) {
        candidate.setApprovalStatus(approvalStatus);
        candidate.setPublished(true);
        if (row.getPendingSnapshot() != null) {
            BeanUtils.copyProperties(candidate, row, "revision", "auditDetails", "pendingSnapshot", "proposed");
        }
        row.setPendingSnapshot(null);
        row.setPublished(true);
    }

    public void enrichAudit(VendorAdditionalDetails row, boolean create, VendorAdditionalDetails current, String actor) {
        row.setRevision(create ? 1L : current.getRevision() + 1);
        row.getAuditDetails().setLastModifiedBy(actor);
        row.getAuditDetails().setLastModifiedTime(System.currentTimeMillis());
    }

    public VendorAdditionalDetails snapshot(VendorAdditionalDetails row) {
        var copy = journal.read(journal.encode(row));
        copy.setProposed(journal.read(row.getPendingSnapshot()));
        if (copy.getProposed() != null) {
            copy.getProposed().setRevision(row.getRevision());
        }
        return copy;
    }

    public VendorAdditionalDetails visible(VendorAdditionalDetails v, RequestInfo info) {
        if (!has(info, APPROVER, ADMIN)) {
            redact(v);
        }
        return v;
    }

    private void restoreMasked(VendorAdditionalDetails input, VendorAdditionalDetails base) {
        var target = new BeanWrapperImpl(input);
        var source = new BeanWrapperImpl(base);
        for (String field : MASKED_FIELDS) {
            String value = (String) target.getPropertyValue(field);
            if (value != null && value.startsWith("****")) {
                target.setPropertyValue(field, source.getPropertyValue(field));
            }
        }
    }
}
