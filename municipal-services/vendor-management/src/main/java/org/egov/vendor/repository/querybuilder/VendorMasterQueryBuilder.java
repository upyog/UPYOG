package org.egov.vendor.repository.querybuilder;

import org.egov.vendor.web.models.VendorMaster;
import org.egov.vendor.web.models.VendorMasterSearchCriteria;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Component
public class VendorMasterQueryBuilder {

    public String getFindByIdQuery() {
        return "SELECT vendor_master_id, vendor_id, tenant_id, code, name, vendor_email, "
                + "contact_person, vendor_mobile_number, ifsc_code, bank, bank_account_number, "
                + "narration, pan_no, gst_tin_no, gst_registered_state, vendor_type, "
                + "registration_no, entity_type, correspondence_address_line1, correspondence_address_line2, "
                + "correspondence_city, correspondence_state, correspondence_pin, "
                + "permanent_address_line1, permanent_address_line2, permanent_city, "
                + "permanent_state, permanent_pin, fax_number, company_website_url, "
                + "previous_name, blacklist_reason, blacklist_order_reference, application_number, "
                + "integration_mode, approval_status, status, active, epf_no, esi_no, "
                + "revision, configuration_version, review_id, submitted_by, pending_snapshot, "
                + "published, audit_created_by, audit_last_modified_by, audit_created_time, "
                + "audit_last_modified_time "
                + "FROM ug_vendor_master WHERE vendor_master_id = ?";
    }

    public String getSearchQuery(VendorMasterSearchCriteria criteria, List<Object> preparedStmtList) {
        StringBuilder sql = new StringBuilder(
                "SELECT vendor_master_id, vendor_id, tenant_id, code, name, vendor_email, "
                        + "contact_person, vendor_mobile_number, ifsc_code, bank, bank_account_number, "
                        + "narration, pan_no, gst_tin_no, gst_registered_state, vendor_type, "
                        + "registration_no, entity_type, correspondence_address_line1, correspondence_address_line2, "
                        + "correspondence_city, correspondence_state, correspondence_pin, "
                        + "permanent_address_line1, permanent_address_line2, permanent_city, "
                        + "permanent_state, permanent_pin, fax_number, company_website_url, "
                        + "previous_name, blacklist_reason, blacklist_order_reference, application_number, "
                        + "integration_mode, approval_status, status, active, epf_no, esi_no, "
                        + "revision, configuration_version, review_id, submitted_by, pending_snapshot, "
                        + "published, audit_created_by, audit_last_modified_by, audit_created_time, "
                        + "audit_last_modified_time "
                        + "FROM ug_vendor_master WHERE tenant_id = ?");
        preparedStmtList.add(criteria.getTenantId());

        addEqual(sql, preparedStmtList, "vendor_master_id", criteria.getVendorMasterId());
        addEqual(sql, preparedStmtList, "vendor_id", criteria.getVendorId());
        addEqual(sql, preparedStmtList, "registration_no", criteria.getRegistrationNo());
        addEqual(sql, preparedStmtList, "application_number", criteria.getApplicationNumber());
        addEqual(sql, preparedStmtList, "vendor_type", criteria.getVendorType());

        if (criteria.getCode() != null && !criteria.getCode().isBlank()) {
            sql.append(" AND LOWER(code) = ?");
            preparedStmtList.add(criteria.getCode().strip().toLowerCase(Locale.ROOT));
        }
        if (criteria.getName() != null && !criteria.getName().isBlank()) {
            sql.append(" AND LOWER(name) LIKE ?");
            preparedStmtList.add("%" + criteria.getName().strip().toLowerCase(Locale.ROOT) + "%");
        }

        addEqual(sql, preparedStmtList, "status", criteria.getStatus());
        addEqual(sql, preparedStmtList, "approval_status", criteria.getApprovalStatus());
        addIn(sql, preparedStmtList, "review_id", criteria.getReviewIds());
        addIn(sql, preparedStmtList, "approval_status", criteria.getApprovalStatuses());

        sql.append(" ORDER BY code ASC");

        int offset = criteria.getOffset() == null ? 0 : Math.max(criteria.getOffset(), 0);
        if (criteria.getLimit() != null) {
            int limit = Math.max(criteria.getLimit(), 1);
            sql.append(" LIMIT ? OFFSET ?");
            preparedStmtList.add(limit);
            preparedStmtList.add(offset);
        } else if (offset > 0) {
            sql.append(" OFFSET ?");
            preparedStmtList.add(offset);
        }
        return sql.toString();
    }

    public String getIdentityCandidatesQuery(VendorMaster vendor, List<Object> preparedStmtList) {
        List<String> predicates = new ArrayList<>();
        predicates.add("pending_snapshot IS NOT NULL");

        if (vendor.getCode() != null) {
            predicates.add("LOWER(code) = ?");
            preparedStmtList.add(vendor.getCode().toLowerCase(Locale.ROOT));
        }
        if (vendor.getGstTinNo() != null) {
            predicates.add("UPPER(gst_tin_no) = ?");
            preparedStmtList.add(vendor.getGstTinNo().toUpperCase(Locale.ROOT));
        }
        if (vendor.getPanNo() != null) {
            predicates.add("UPPER(pan_no) = ?");
            preparedStmtList.add(vendor.getPanNo().toUpperCase(Locale.ROOT));
        }
        if (vendor.getBankAccountNumber() != null) {
            predicates.add("bank_account_number = ?");
            preparedStmtList.add(vendor.getBankAccountNumber());
        }
        if (vendor.getVendorMobileNumber() != null) {
            predicates.add("vendor_mobile_number = ?");
            preparedStmtList.add(vendor.getVendorMobileNumber());
        }

        preparedStmtList.add(0, vendor.getTenantId());
        return "SELECT vendor_master_id, vendor_id, tenant_id, code, name, vendor_email, "
                + "contact_person, vendor_mobile_number, ifsc_code, bank, bank_account_number, "
                + "narration, pan_no, gst_tin_no, gst_registered_state, vendor_type, "
                + "registration_no, entity_type, correspondence_address_line1, correspondence_address_line2, "
                + "correspondence_city, correspondence_state, correspondence_pin, "
                + "permanent_address_line1, permanent_address_line2, permanent_city, "
                + "permanent_state, permanent_pin, fax_number, company_website_url, "
                + "previous_name, blacklist_reason, blacklist_order_reference, application_number, "
                + "integration_mode, approval_status, status, active, epf_no, esi_no, "
                + "revision, configuration_version, review_id, submitted_by, pending_snapshot, "
                + "published, audit_created_by, audit_last_modified_by, audit_created_time, "
                + "audit_last_modified_time "
                + "FROM ug_vendor_master WHERE tenant_id = ? AND ("
                + String.join(" OR ", predicates) + ")";
    }

    public String getReplayQuery() {
        return "select request_body, snapshot from ug_vendor_master_revision "
                + "where tenant_id=? and actor=? and request_key=?";
    }

    public String getHistoryQuery() {
        return "select revision,actor,action,remark,occurred_at,snapshot from ug_vendor_master_revision "
                + "where tenant_id=? and vendor_master_id=? order by revision desc";
    }

    private static void addEqual(StringBuilder sql, List<Object> params, String column, String value) {
        if (value != null) {
            sql.append(" AND ").append(column).append(" = ?");
            params.add(value);
        }
    }

    private static void addIn(StringBuilder sql, List<Object> params, String column, List<String> values) {
        if (values == null || values.isEmpty()) {
            return;
        }
        List<String> nonBlank = values.stream()
                .filter(v -> v != null && !v.isBlank())
                .map(String::strip)
                .toList();
        if (nonBlank.isEmpty()) {
            return;
        }
        String placeholders = String.join(", ", nonBlank.stream().map(v -> "?").toList());
        sql.append(" AND ").append(column).append(" IN (").append(placeholders).append(")");
        params.addAll(nonBlank);
    }
}
