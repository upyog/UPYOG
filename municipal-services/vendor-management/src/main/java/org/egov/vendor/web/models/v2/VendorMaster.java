package org.egov.vendor.web.models.v2;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonUnwrapped;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.egov.vendor.web.models.AuditDetails;

import java.util.List;

@Data
@NoArgsConstructor
public class VendorMaster {

    private Long revision;
    private String configurationVersion;
    private String reviewId;
    private String submittedBy;
    private boolean published;
    @JsonIgnore
    private String pendingSnapshot;
    private VendorMaster proposed;
    private List<String> warnings;
    private String vendorMasterId;
    private String vendorId;
    private String tenantId;
    private String code;
    private String name;
    private String vendorEmail;
    private String contactPerson;
    private String vendorMobileNumber;
    private String ifscCode;
    private String bank;
    private String bankAccountNumber;
    private String narration;
    private String panNo;
    private String gstTinNo;
    private String gstRegisteredState;
    private String vendorType;
    private String registrationNo;
    private String entityType;
    private String correspondenceAddressLine1;
    private String correspondenceAddressLine2;
    private String correspondenceCity;
    private String correspondenceState;
    private String correspondencePin;
    private String permanentAddressLine1;
    private String permanentAddressLine2;
    private String permanentCity;
    private String permanentState;
    private String permanentPin;
    private String faxNumber;
    private String companyWebsiteUrl;
    private String previousName;
    private String blacklistReason;
    private String blacklistOrderReference;
    private String applicationNumber;
    private String integrationMode;
    private String approvalStatus;
    private String status;
    private boolean active;
    private String epfNo;
    private String esiNo;

    @JsonUnwrapped
    private AuditDetails auditDetails;
}
