
package org.egov.vendor.web.models;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonUnwrapped;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.persistence.*;
import jakarta.validation.Valid;

import java.util.List;

@Entity
@Data
@NoArgsConstructor
@Table(name = "eg_Vendor_Additional_Details")
public class VendorAdditionalDetails {

    private Long revision;
    @Column(name = "configuration_version")
    private String configurationVersion;
    @Column(name = "review_id")
    private String reviewId;
    @Column(name = "submitted_by")
    private String submittedBy;
    private boolean published;
    @JsonIgnore
    @Column(name = "pending_snapshot")
    private String pendingSnapshot;
    @Transient
    private VendorAdditionalDetails proposed;
    @Transient
    private List<String> warnings;
    @Id
    @Column(name = "vendor_additional_details_id")
    private String vendorAdditionalDetailsId;

    @Column(name = "vendor_id", length = 64)
    private String vendorId;

    @Column(name = "tenant_Id", nullable = false, length = 64)
    private String tenantId;

    @Column(name = "code", nullable = false, length = 64)
    private String code;

    @Column(name = "name", nullable = false, length = 100)
    private String name;

    @Column(name = "vendor_email", length = 255)
    private String vendorEmail;

    @Column(name = "contact_person", nullable = false, length = 100)
    private String contactPerson;

    @Column(name = "vendor_mobile_number", nullable = false, length = 15)
    private String vendorMobileNumber;

    @Column(name = "ifsc_code", length = 11)
    private String ifscCode;

    @Column(name = "bank", length = 100)
    private String bank;

    @Column(name = "bank_account_number", length = 20)
    private String bankAccountNumber;

    @Column(name = "narration", length = 500)
    private String narration;

    @Column(name = "pan_no", length = 15)
    private String panNo;

    @Column(name = "gst_tin_no", length = 15)
    private String gstTinNo;

    @Column(name = "gst_registered_state", length = 100)
    private String gstRegisteredState;

    @Column(name = "vendor_type", nullable = false, length = 64)
    private String vendorType;

    @Column(name = "registration_no", length = 50)
    private String registrationNo;

    @Column(name = "entity_type", length = 32)
    private String entityType;

    @Column(name = "correspondence_address_line1", length = 250)
    private String correspondenceAddressLine1;

    @Column(name = "correspondence_address_line2", length = 250)
    private String correspondenceAddressLine2;

    @Column(name = "correspondence_city", length = 100)
    private String correspondenceCity;

    @Column(name = "correspondence_state", length = 100)
    private String correspondenceState;

    @Column(name = "correspondence_pin", length = 6)
    private String correspondencePin;

    @Column(name = "permanent_address_line1", length = 250)
    private String permanentAddressLine1;

    @Column(name = "permanent_address_line2", length = 250)
    private String permanentAddressLine2;

    @Column(name = "permanent_city", length = 100)
    private String permanentCity;

    @Column(name = "permanent_state", length = 100)
    private String permanentState;

    @Column(name = "permanent_pin", length = 6)
    private String permanentPin;

    @Column(name = "fax_number", length = 20)
    private String faxNumber;

    @Column(name = "company_website_url", length = 255)
    private String companyWebsiteUrl;

    @Column(name = "previous_name", length = 100)
    private String previousName;

    @Column(name = "blacklist_reason", length = 500)
    private String blacklistReason;

    @Column(name = "blacklist_order_reference", length = 100)
    private String blacklistOrderReference;

    @Column(name = "application_number", length = 64)
    private String applicationNumber;

    @Column(name = "integration_mode", nullable = false, length = 32)
    private String integrationMode;

    @Column(name = "approval_status", length = 32)
    private String approvalStatus;

    @Column(name = "status", nullable = false)
    private String status;

    @Column(name = "active", nullable = false)
    private boolean active;

    @Column(name = "epf_no", length = 30)
    private String epfNo;

    @Column(name = "esi_no", length = 20)
    private String esiNo;

    @Embedded
    @AttributeOverrides({
            @AttributeOverride(name = "createdBy", column = @Column(name = "audit_created_by")),
            @AttributeOverride(name = "lastModifiedBy", column = @Column(name = "audit_last_modified_by")),
            @AttributeOverride(name = "createdTime", column = @Column(name = "audit_created_time")),
            @AttributeOverride(name = "lastModifiedTime", column = @Column(name = "audit_last_modified_time"))
    })
    @JsonUnwrapped
    private AuditDetails auditDetails;

}
