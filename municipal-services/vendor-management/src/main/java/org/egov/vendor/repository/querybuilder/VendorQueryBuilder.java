package org.egov.vendor.repository.querybuilder;

import org.egov.vendor.web.models.SearchCriteria;
import org.egov.vendor.web.models.VendorAdditionalDetails;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Component
public class VendorQueryBuilder {

    public static final String VENDOR_COLUMNS = """
            vendor_additional_details_id, vendor_id, tenant_id, code, name, vendor_email,
            contact_person, vendor_mobile_number, ifsc_code, bank, bank_account_number,
            narration, pan_no, gst_tin_no, gst_registered_state, vendor_type,
            registration_no, entity_type, correspondence_address_line1, correspondence_address_line2,
            correspondence_city, correspondence_state, correspondence_pin,
            permanent_address_line1, permanent_address_line2, permanent_city,
            permanent_state, permanent_pin, fax_number, company_website_url,
            previous_name, blacklist_reason, blacklist_order_reference, application_number,
            integration_mode, approval_status, status, active, epf_no, esi_no,
            revision, configuration_version, review_id, submitted_by, pending_snapshot,
            published, audit_created_by, audit_last_modified_by, audit_created_time,
            audit_last_modified_time
            """;

    private static final String UPSERT_VENDOR_QUERY = """
            INSERT INTO eg_vendor_additional_details (
                vendor_additional_details_id, vendor_id, tenant_id, code, name, vendor_email,
                contact_person, vendor_mobile_number, ifsc_code, bank, bank_account_number,
                narration, pan_no, gst_tin_no, gst_registered_state, vendor_type,
                registration_no, entity_type, correspondence_address_line1, correspondence_address_line2,
                correspondence_city, correspondence_state, correspondence_pin,
                permanent_address_line1, permanent_address_line2, permanent_city,
                permanent_state, permanent_pin, fax_number, company_website_url,
                previous_name, blacklist_reason, blacklist_order_reference, application_number,
                integration_mode, approval_status, status, active, epf_no, esi_no,
                revision, configuration_version, review_id, submitted_by, pending_snapshot,
                published, audit_created_by, audit_last_modified_by, audit_created_time,
                audit_last_modified_time
            ) VALUES (
                ?, ?, ?, ?, ?, ?, ?, ?, ?, ?,
                ?, ?, ?, ?, ?, ?, ?, ?, ?, ?,
                ?, ?, ?, ?, ?, ?, ?, ?, ?, ?,
                ?, ?, ?, ?, ?, ?, ?, ?, ?, ?,
                ?, ?, ?, ?, ?, ?, ?, ?, ?, ?
            )
            ON CONFLICT (vendor_additional_details_id) DO UPDATE SET
                vendor_id = EXCLUDED.vendor_id,
                tenant_id = EXCLUDED.tenant_id,
                code = EXCLUDED.code,
                name = EXCLUDED.name,
                vendor_email = EXCLUDED.vendor_email,
                contact_person = EXCLUDED.contact_person,
                vendor_mobile_number = EXCLUDED.vendor_mobile_number,
                ifsc_code = EXCLUDED.ifsc_code,
                bank = EXCLUDED.bank,
                bank_account_number = EXCLUDED.bank_account_number,
                narration = EXCLUDED.narration,
                pan_no = EXCLUDED.pan_no,
                gst_tin_no = EXCLUDED.gst_tin_no,
                gst_registered_state = EXCLUDED.gst_registered_state,
                vendor_type = EXCLUDED.vendor_type,
                registration_no = EXCLUDED.registration_no,
                entity_type = EXCLUDED.entity_type,
                correspondence_address_line1 = EXCLUDED.correspondence_address_line1,
                correspondence_address_line2 = EXCLUDED.correspondence_address_line2,
                correspondence_city = EXCLUDED.correspondence_city,
                correspondence_state = EXCLUDED.correspondence_state,
                correspondence_pin = EXCLUDED.correspondence_pin,
                permanent_address_line1 = EXCLUDED.permanent_address_line1,
                permanent_address_line2 = EXCLUDED.permanent_address_line2,
                permanent_city = EXCLUDED.permanent_city,
                permanent_state = EXCLUDED.permanent_state,
                permanent_pin = EXCLUDED.permanent_pin,
                fax_number = EXCLUDED.fax_number,
                company_website_url = EXCLUDED.company_website_url,
                previous_name = EXCLUDED.previous_name,
                blacklist_reason = EXCLUDED.blacklist_reason,
                blacklist_order_reference = EXCLUDED.blacklist_order_reference,
                application_number = EXCLUDED.application_number,
                integration_mode = EXCLUDED.integration_mode,
                approval_status = EXCLUDED.approval_status,
                status = EXCLUDED.status,
                active = EXCLUDED.active,
                epf_no = EXCLUDED.epf_no,
                esi_no = EXCLUDED.esi_no,
                revision = EXCLUDED.revision,
                configuration_version = EXCLUDED.configuration_version,
                review_id = EXCLUDED.review_id,
                submitted_by = EXCLUDED.submitted_by,
                pending_snapshot = EXCLUDED.pending_snapshot,
                published = EXCLUDED.published,
                audit_created_by = EXCLUDED.audit_created_by,
                audit_last_modified_by = EXCLUDED.audit_last_modified_by,
                audit_created_time = EXCLUDED.audit_created_time,
                audit_last_modified_time = EXCLUDED.audit_last_modified_time
            """;

    public String getFindByIdQuery() {
        return "SELECT " + VENDOR_COLUMNS
                + " FROM eg_vendor_additional_details WHERE vendor_additional_details_id = ?";
    }

    public String getUpsertQuery() {
        return UPSERT_VENDOR_QUERY;
    }

    public String getSearchQuery(SearchCriteria criteria, List<Object> preparedStmtList) {
        StringBuilder sql = new StringBuilder("SELECT ")
                .append(VENDOR_COLUMNS)
                .append(" FROM eg_vendor_additional_details WHERE tenant_id = ?");
        preparedStmtList.add(criteria.getTenantId());

        addEqual(sql, preparedStmtList, "vendor_additional_details_id", criteria.getVendorAdditionalDetailsId());
        addEqual(sql, preparedStmtList, "vendor_id", criteria.getVendorId());
        addEqual(sql, preparedStmtList, "registration_no", criteria.getRegistrationNo());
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

    public String getIdentityCandidatesQuery(VendorAdditionalDetails vendor, List<Object> preparedStmtList) {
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
        return "SELECT " + VENDOR_COLUMNS
                + " FROM eg_vendor_additional_details WHERE tenant_id = ? AND ("
                + String.join(" OR ", predicates) + ")";
    }

    private static void addEqual(StringBuilder sql, List<Object> params, String column, String value) {
        if (value != null) {
            sql.append(" AND ").append(column).append(" = ?");
            params.add(value);
        }
    }
}
