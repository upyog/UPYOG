package org.egov.vendor.repository.rowmapper;

import org.egov.vendor.web.models.AuditDetails;
import org.egov.vendor.web.models.VendorAdditionalDetails;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Component;

import java.sql.ResultSet;
import java.sql.SQLException;

@Component
public class VendorRowMapper implements RowMapper<VendorAdditionalDetails> {

    @Override
    public VendorAdditionalDetails mapRow(ResultSet rs, int rowNum) throws SQLException {
        VendorAdditionalDetails v = new VendorAdditionalDetails();
        v.setVendorAdditionalDetailsId(rs.getString("vendor_additional_details_id"));
        v.setVendorId(rs.getString("vendor_id"));
        v.setTenantId(rs.getString("tenant_id"));
        v.setCode(rs.getString("code"));
        v.setName(rs.getString("name"));
        v.setVendorEmail(rs.getString("vendor_email"));
        v.setContactPerson(rs.getString("contact_person"));
        v.setVendorMobileNumber(rs.getString("vendor_mobile_number"));
        v.setIfscCode(rs.getString("ifsc_code"));
        v.setBank(rs.getString("bank"));
        v.setBankAccountNumber(rs.getString("bank_account_number"));
        v.setNarration(rs.getString("narration"));
        v.setPanNo(rs.getString("pan_no"));
        v.setGstTinNo(rs.getString("gst_tin_no"));
        v.setGstRegisteredState(rs.getString("gst_registered_state"));
        v.setVendorType(rs.getString("vendor_type"));
        v.setRegistrationNo(rs.getString("registration_no"));
        v.setEntityType(rs.getString("entity_type"));
        v.setCorrespondenceAddressLine1(rs.getString("correspondence_address_line1"));
        v.setCorrespondenceAddressLine2(rs.getString("correspondence_address_line2"));
        v.setCorrespondenceCity(rs.getString("correspondence_city"));
        v.setCorrespondenceState(rs.getString("correspondence_state"));
        v.setCorrespondencePin(rs.getString("correspondence_pin"));
        v.setPermanentAddressLine1(rs.getString("permanent_address_line1"));
        v.setPermanentAddressLine2(rs.getString("permanent_address_line2"));
        v.setPermanentCity(rs.getString("permanent_city"));
        v.setPermanentState(rs.getString("permanent_state"));
        v.setPermanentPin(rs.getString("permanent_pin"));
        v.setFaxNumber(rs.getString("fax_number"));
        v.setCompanyWebsiteUrl(rs.getString("company_website_url"));
        v.setPreviousName(rs.getString("previous_name"));
        v.setBlacklistReason(rs.getString("blacklist_reason"));
        v.setBlacklistOrderReference(rs.getString("blacklist_order_reference"));
        v.setApplicationNumber(rs.getString("application_number"));
        v.setIntegrationMode(rs.getString("integration_mode"));
        v.setApprovalStatus(rs.getString("approval_status"));
        v.setStatus(rs.getString("status"));
        v.setActive(rs.getBoolean("active"));
        v.setEpfNo(rs.getString("epf_no"));
        v.setEsiNo(rs.getString("esi_no"));
        v.setRevision(getLong(rs, "revision"));
        v.setConfigurationVersion(rs.getString("configuration_version"));
        v.setReviewId(rs.getString("review_id"));
        v.setSubmittedBy(rs.getString("submitted_by"));
        v.setPendingSnapshot(rs.getString("pending_snapshot"));
        v.setPublished(rs.getBoolean("published"));

        String createdBy = rs.getString("audit_created_by");
        String lastModifiedBy = rs.getString("audit_last_modified_by");
        Long createdTime = getLong(rs, "audit_created_time");
        Long lastModifiedTime = getLong(rs, "audit_last_modified_time");
        if (createdBy != null || lastModifiedBy != null || createdTime != null || lastModifiedTime != null) {
            v.setAuditDetails(AuditDetails.builder()
                    .createdBy(createdBy)
                    .lastModifiedBy(lastModifiedBy)
                    .createdTime(createdTime)
                    .lastModifiedTime(lastModifiedTime)
                    .build());
        }
        return v;
    }

    private static Long getLong(ResultSet rs, String column) throws SQLException {
        long value = rs.getLong(column);
        return rs.wasNull() ? null : value;
    }
}
