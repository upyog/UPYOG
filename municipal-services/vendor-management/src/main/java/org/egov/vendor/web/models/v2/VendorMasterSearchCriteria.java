package org.egov.vendor.web.models.v2;

import lombok.Data;

@Data
public class VendorMasterSearchCriteria {
    private String vendorMasterId;
    private String tenantId;
    private String vendorId;
    private String status;
    private String vendorType;
    private String registrationNo;
    private String code;
    private String name;
    private String approvalStatus;
    private String integrationMode;
    private Integer offset;
    private Integer limit;
}
