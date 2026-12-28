package org.egov.vendor.utils;

import com.fasterxml.jackson.databind.JsonNode;
import org.egov.tracer.model.CustomException;
import org.egov.vendor.repository.VendorJdbcRepository;
import org.egov.vendor.service.VendorJournal;
import org.egov.vendor.web.models.VendorAdditionalDetails;
import org.egov.vendor.web.models.VendorAdditionalDetailsRequest;
import org.springframework.beans.BeanWrapperImpl;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

@Component
public class VendorValidator {

    public static final String FORWARD = "FORWARD_TO_APPROVER";

    public static final Map<String, Integer> COLUMN_LENGTHS = createColumnLengths();

    private static Map<String, Integer> createColumnLengths() {
        var lengths = new LinkedHashMap<String, Integer>();
        lengths.put("vendorAdditionalDetailsId", 64);
        lengths.put("vendorId", 64);
        lengths.put("tenantId", 64);
        lengths.put("code", 64);
        lengths.put("name", 100);
        lengths.put("vendorEmail", 255);
        lengths.put("contactPerson", 100);
        lengths.put("vendorMobileNumber", 15);
        lengths.put("ifscCode", 11);
        lengths.put("bank", 100);
        lengths.put("bankAccountNumber", 20);
        lengths.put("narration", 500);
        lengths.put("panNo", 15);
        lengths.put("gstTinNo", 15);
        lengths.put("gstRegisteredState", 100);
        lengths.put("vendorType", 64);
        lengths.put("registrationNo", 50);
        lengths.put("entityType", 32);
        lengths.put("correspondenceAddressLine1", 250);
        lengths.put("correspondenceAddressLine2", 250);
        lengths.put("correspondenceCity", 100);
        lengths.put("correspondenceState", 100);
        lengths.put("correspondencePin", 6);
        lengths.put("permanentAddressLine1", 250);
        lengths.put("permanentAddressLine2", 250);
        lengths.put("permanentCity", 100);
        lengths.put("permanentState", 100);
        lengths.put("permanentPin", 6);
        lengths.put("faxNumber", 20);
        lengths.put("companyWebsiteUrl", 255);
        lengths.put("previousName", 100);
        lengths.put("blacklistReason", 500);
        lengths.put("blacklistOrderReference", 100);
        lengths.put("applicationNumber", 64);
        lengths.put("integrationMode", 32);
        lengths.put("approvalStatus", 32);
        lengths.put("status", 64);
        lengths.put("epfNo", 30);
        lengths.put("esiNo", 20);
        lengths.put("configurationVersion", 64);
        lengths.put("reviewId", 64);
        lengths.put("submittedBy", 64);
        return Map.copyOf(lengths);
    }

    public static final List<String> REQUIRED_FIELDS = List.of(
            "code",
            "name",
            "vendorType",
            "entityType",
            "status",
            "integrationMode",
            "contactPerson",
            "vendorMobileNumber",
            "correspondenceAddressLine1",
            "correspondenceCity",
            "correspondenceState",
            "correspondencePin",
            "permanentAddressLine1",
            "permanentCity",
            "permanentState",
            "permanentPin",
            "gstTinNo",
            "gstRegisteredState",
            "ifscCode",
            "bankAccountNumber",
            "registrationNo",
            "panNo"
    );

    public static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    public void validateRequestPresent(VendorAdditionalDetailsRequest request) {
        if (request == null || request.getVendorAdditionalDetails() == null) {
            throw new CustomException("VC01", "VendorAdditionalDetails required");
        }
    }

    public void validateCreateAction(boolean create, String action) {
        if (create && !FORWARD.equals(action)) {
            throw new CustomException("VC09", "Create must forward for approval");
        }
    }

    public void validateRequestKey(String key) {
        if (isBlank(key) || key.length() > 128) {
            throw new CustomException("VC09", "Provide a unique requestId up to 128 characters");
        }
    }

    public void validateVendorId(String id) {
        if (isBlank(id)) {
            throw new CustomException("VC01", "vendorAdditionalDetailsId required");
        }
    }

    public void validateRevision(VendorAdditionalDetails input, VendorAdditionalDetails current) {
        if (!Objects.equals(input.getRevision(), current.getRevision())) {
            throw new CustomException("VC09", "Stale edit. Reload vendor");
        }
    }

    public void validateSubmitPreconditions(VendorAdditionalDetails old, String actor, boolean resubmit) {
        if (old == null) {
            return;
        }
        String expectedStatus = resubmit ? "SENT_BACK" : "APPROVED";
        if (!expectedStatus.equals(old.getApprovalStatus())) {
            throw new CustomException("VC09", "Action does not match current approval status");
        }
        if (resubmit && !actor.equals(old.getSubmittedBy())) {
            throw new CustomException("VC09", "Only the initiator can resubmit");
        }
    }

    public void validateImmutability(VendorAdditionalDetails old, VendorAdditionalDetails input) {
        if (!Objects.equals(old.getCode(), input.getCode())
                || !Objects.equals(old.getVendorType(), input.getVendorType())
                || !Objects.equals(old.getVendorId(), input.getVendorId())
                || !Objects.equals(old.getIntegrationMode(), input.getIntegrationMode())) {
            throw new CustomException("VC09",
                    "Vendor code, link, type and integration mode are immutable");
        }
    }

    public void validateReviewPreconditions(VendorAdditionalDetails row, String actor, String action, String comment) {
        if (actor.equals(row.getSubmittedBy())) {
            throw new CustomException("VC09", "Maker cannot review own request");
        }
        if ("APPROVED".equals(row.getApprovalStatus()) || "SENT_BACK".equals(row.getApprovalStatus())) {
            throw new CustomException("VC09", "No request awaiting approval");
        }
        if ("SEND_BACK".equals(action) && isBlank(comment)) {
            throw new CustomException("VC01.comment", "A rejection remark is required");
        }
    }

    public static void validateVendor(VendorAdditionalDetails v, JsonNode masters, JsonNode policy) {
        boolean individual = "INDIVIDUAL".equals(v.getEntityType());
        var errors = new LinkedHashMap<String, String>();
        var fields = new BeanWrapperImpl(v);

        JsonNode configuredRequired = policy == null ? null : policy.path("required");
        if (configuredRequired != null && configuredRequired.isArray() && !configuredRequired.isEmpty()) {
            for (JsonNode item : configuredRequired) {
                String field = item.asText();
                if (individual && "registrationNo".equals(field)) {
                    continue;
                }
                if (isBlank((String) fields.getPropertyValue(field))) {
                    errors.put("VC01." + field, field + " is required");
                }
            }
        } else {
            for (String field : REQUIRED_FIELDS) {
                if (individual && "registrationNo".equals(field)) {
                    continue;
                }
                if (isBlank((String) fields.getPropertyValue(field))) {
                    errors.put("VC01." + field, field + " is required");
                }
            }
        }
        if (isBlank(v.getIntegrationMode())) {
            errors.putIfAbsent("VC01.integrationMode", "integrationMode is required");
        }

        for (var entry : COLUMN_LENGTHS.entrySet()) {
            String key = entry.getKey();
            int columnLength = entry.getValue();
            String value = (String) fields.getPropertyValue(key);
            if (value == null) {
                continue;
            }
            int max = policy == null
                    ? columnLength
                    : Math.min(columnLength, policy.path("lengths").path(key).asInt(columnLength));
            if (value.length() > max) {
                errors.put("VC02." + key, key + " exceeds " + max + " characters");
            }
            if (policy != null) {
                String pattern = policy.path("patterns").path(key).asText(null);
                if ("registrationNo".equals(key) && v.getEntityType() != null) {
                    pattern = policy.path("registrationPatterns").path(v.getEntityType()).asText(pattern);
                }
                if (pattern != null && !value.matches(pattern)) {
                    errors.putIfAbsent("VC02." + key, key + " must match " + pattern);
                }
            }
        }

        if (!isBlank(v.getVendorType())) {
            checkMaster(masters, "VendorType", v.getVendorType(), errors);
        }
        if (!isBlank(v.getEntityType())) {
            checkMaster(masters, "EntityType", v.getEntityType(), errors);
        }
        if (!isBlank(v.getStatus())) {
            checkMaster(masters, "VendorStatus", v.getStatus(), errors);
        }
        if (!isBlank(v.getIntegrationMode())) {
            checkMaster(masters, "IntegrationMode", v.getIntegrationMode(), errors);
        }

        if (policy != null) {
            JsonNode states = policy.path("states");
            String gstStateCode = null;
            if (!isBlank(v.getGstRegisteredState())) {
                gstStateCode = resolveEntry(states, v.getGstRegisteredState());
                if (gstStateCode == null) {
                    errors.put("VC03.gstRegisteredState", "Select a configured GST state/UT");
                }
            }
            if (!isBlank(v.getPermanentState()) && resolveEntry(states, v.getPermanentState()) == null) {
                errors.put("VC02.permanentState", "Select a configured state/UT");
            }
            if (!isBlank(v.getCorrespondenceState()) && resolveEntry(states, v.getCorrespondenceState()) == null) {
                errors.put("VC02.correspondenceState", "Select a configured state/UT");
            }

            String gst = v.getGstTinNo();
            if (gst != null && gst.length() == 15) {
                if (gstStateCode != null && !gst.substring(0, 2).equals(gstStateCode)) {
                    errors.put("VC03.gstRegisteredState", "GST registered state must match first two digits of GSTIN");
                }
                if (v.getPanNo() != null && !gst.substring(2, 12).equals(v.getPanNo())) {
                    errors.put("VC03.panNo", "PAN must match the PAN inside GSTIN");
                }
            }

            if (!isBlank(v.getBank())) {
                String ifscPrefix = resolveEntry(policy.path("banks"), v.getBank());
                if (ifscPrefix == null) {
                    errors.put("VC02.bank", "Select a configured bank");
                } else if (!isBlank(v.getIfscCode()) && !v.getIfscCode().startsWith(ifscPrefix)) {
                    errors.put("VC03.ifscCode", "IFSC does not match the selected bank");
                }
            }
        }

        if ("BLACKLISTED_DEBARRED".equals(v.getStatus())) {
            if (isBlank(v.getBlacklistReason())) {
                errors.put("VC07.blacklistReason", "Provide a blacklist reason");
            }
            if (isBlank(v.getBlacklistOrderReference())) {
                errors.put("VC07.blacklistOrderReference", "Provide the order reference");
            }
        }
        if (!errors.isEmpty()) {
            throw new CustomException(errors);
        }
    }

    private static String resolveEntry(JsonNode entries, String input) {
        if (entries == null || !entries.isObject() || input == null) {
            return null;
        }
        var iterator = entries.fields();
        while (iterator.hasNext()) {
            var entry = iterator.next();
            if (entry.getKey().equalsIgnoreCase(input) || entry.getValue().asText().equalsIgnoreCase(input)) {
                return entry.getValue().asText();
            }
        }
        return null;
    }

    public List<String> validateIdentity(VendorAdditionalDetails v,
                                         VendorJdbcRepository vendors,
                                         VendorJournal journal) {
        Set<String> warnings = new LinkedHashSet<>();
        // Proposed changes are snapshots. Published rows can be narrowed in SQL before checking warnings.
        for (var other : vendors.findIdentityCandidates(v)) {
            if (other.getVendorAdditionalDetailsId().equals(v.getVendorAdditionalDetailsId())) {
                continue;
            }
            if (other.getCode().equalsIgnoreCase(v.getCode())) {
                throw new CustomException("VC05.code", "Code already exists");
            }
            compare(v, other, warnings);
            if (other.getPendingSnapshot() != null) {
                compare(v, journal.read(other.getPendingSnapshot()), warnings);
            }
        }
        return List.copyOf(warnings);
    }

    public static void compare(VendorAdditionalDetails v, VendorAdditionalDetails other, Set<String> warnings) {
        if (!"ACTIVE".equalsIgnoreCase(other.getStatus())) {
            return;
        }
        if (v.isActive() && v.getGstTinNo() != null && v.getGstTinNo().equalsIgnoreCase(other.getGstTinNo())) {
            throw new CustomException("VC06.gstTinNo", "Active vendor already uses GST/TIN");
        }
        if (v.isActive() && v.getPanNo() != null && v.getPanNo().equalsIgnoreCase(other.getPanNo())) {
            throw new CustomException("VC06.panNo", "Active vendor already uses PAN");
        }
        if (v.getBankAccountNumber() != null && v.getBankAccountNumber().equals(other.getBankAccountNumber())) {
            warnings.add("VC06: Bank account already in use");
        }
        if (normalizedName(v.getName()).equals(normalizedName(other.getName()))
                && Objects.equals(v.getVendorMobileNumber(), other.getVendorMobileNumber())) {
            warnings.add("VC06: Name and mobile match another vendor");
        }
    }

    private static String normalizedName(String name) {
        return name == null ? "" : name.strip().replaceAll("\\s+", " ").toUpperCase(Locale.ROOT);
    }

    private static void checkMaster(JsonNode masters, String master, String value, Map<String, String> errors) {
        for (var entry : masters.path(master)) {
            if (entry.asText().equals(value)) {
                return;
            }
        }
        errors.put("VC02." + master, "Select an active " + master);
    }
}
