package org.egov.vendor.service;

import lombok.RequiredArgsConstructor;
import org.egov.vendor.utils.VendorMasterValidator;
import org.egov.vendor.utils.VendorUtil;
import org.egov.vendor.web.models.VendorMaster;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.BeanWrapperImpl;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

import static org.egov.vendor.service.VendorMasterAccess.redact;
import static org.egov.vendor.service.VendorMasterRules.blank;

@Service
@RequiredArgsConstructor
public class VendorMasterEnrichmentService {

    private static final Set<String> UPPER = Set.of(
            "code", "vendorType", "entityType", "status", "integrationMode",
            "gstTinNo", "panNo", "ifscCode", "epfNo", "esiNo", "registrationNo");

    private static final List<String> MASKED_FIELDS = List.of(
            "bank", "bankAccountNumber", "ifscCode", "gstTinNo", "panNo");

    private final VendorUtil audit;
    private final VendorMasterJournal journal;

    public void normalize(VendorMaster v) {
        if (blank(v.getEntityType())) {
            v.setEntityType("FIRM");
        }
        BeanWrapperImpl fields = new BeanWrapperImpl(v);
        for (String name : VendorMasterValidator.COLUMN_LENGTHS.keySet()) {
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

    public VendorMaster statusOnly(VendorMaster input, VendorMaster old, boolean resubmit) {
        VendorMaster copy = resubmit && old.getPendingSnapshot() != null
                ? journal.read(old.getPendingSnapshot())
                : snapshot(old);
        copy.setStatus(input.getStatus());
        copy.setBlacklistOrderReference(input.getBlacklistOrderReference());
        copy.setBlacklistReason(input.getBlacklistReason());
        return copy;
    }

    public void prepareSubmissionMetadata(VendorMaster v, VendorMaster old, String actor) {
        boolean first = old == null;
        v.setProposed(null);
        v.setWarnings(null);
        v.setPendingSnapshot(null);
        v.setPublished(false);
        v.setSubmittedBy(actor);
        v.setRevision(first ? 1L : old.getRevision() + 1);
    }

    public void enrichCreateIdentity(VendorMaster v, String actor) {
        v.setVendorMasterId(UUID.randomUUID().toString());
        v.setPreviousName(null);
        v.setAuditDetails(audit.getAuditDetails(actor, true));
    }

    public void enrichUpdateState(VendorMaster v, VendorMaster old, boolean resubmit) {
        VendorMaster base = resubmit && old.getPendingSnapshot() != null ? journal.read(old.getPendingSnapshot()) : old;
        restoreMasked(v, base);
        v.setAuditDetails(old.getAuditDetails());
        v.setPreviousName(old.isPublished() && !Objects.equals(old.getName(), v.getName())
                ? old.getName()
                : old.getPreviousName());
    }

    public void enrichPostValidation(VendorMaster v) {
        v.setActive("ACTIVE".equals(v.getStatus()));
        if (!"BLACKLISTED_DEBARRED".equals(v.getStatus())) {
            v.setBlacklistReason(null);
            v.setBlacklistOrderReference(null);
        }
    }

    public void enrichReviewMetadata(VendorMaster v, VendorMaster old,
                                     String reviewId, boolean first, boolean resubmit) {
        v.setReviewId(reviewId);
        v.setApplicationNumber(first ? reviewId : old.getApplicationNumber());
        if (resubmit) {
            v.setApprovalStatus(old.getApprovalStatus());
        }
    }

    public VendorMaster applySubmissionOutcome(VendorMaster v, VendorMaster old,
                                               boolean first, String actor, String reviewId,
                                               String approvalStatus, List<String> warnings) {
        v.setApprovalStatus(approvalStatus);
        VendorMaster row = first ? v : old;
        if (!first) {
            row.setSubmittedBy(actor);
            row.setReviewId(reviewId);
            row.setApprovalStatus(approvalStatus);
            row.setPendingSnapshot(journal.encode(v));
        }
        row.setWarnings(warnings);
        return row;
    }

    public void applyApproval(VendorMaster row, VendorMaster candidate, String approvalStatus) {
        candidate.setApprovalStatus(approvalStatus);
        candidate.setPublished(true);
        if (row.getPendingSnapshot() != null) {
            BeanUtils.copyProperties(candidate, row, "revision", "auditDetails", "pendingSnapshot", "proposed");
        }
        row.setPendingSnapshot(null);
        row.setPublished(true);
    }

    public void enrichAudit(VendorMaster row, boolean create, VendorMaster current, String actor) {
        row.setRevision(create ? 1L : current.getRevision() + 1);
        if (row.getAuditDetails() == null) {
            row.setAuditDetails(audit.getAuditDetails(actor, create));
        } else {
            row.getAuditDetails().setLastModifiedBy(actor);
            row.getAuditDetails().setLastModifiedTime(System.currentTimeMillis());
        }
    }

    public VendorMaster snapshot(VendorMaster row) {
        VendorMaster copy = journal.read(journal.encode(row));
        copy.setProposed(journal.read(row.getPendingSnapshot()));
        if (copy.getProposed() != null) {
            copy.getProposed().setRevision(row.getRevision());
        }
        return copy;
    }

    public VendorMaster visible(VendorMaster v, boolean canViewSensitive) {
        if (!canViewSensitive) {
            redact(v);
        }
        return v;
    }

    private void restoreMasked(VendorMaster input, VendorMaster base) {
        BeanWrapperImpl target = new BeanWrapperImpl(input);
        BeanWrapperImpl source = new BeanWrapperImpl(base);
        for (String field : MASKED_FIELDS) {
            String value = (String) target.getPropertyValue(field);
            if (value != null && value.startsWith("****")) {
                target.setPropertyValue(field, source.getPropertyValue(field));
            }
        }
    }
}
