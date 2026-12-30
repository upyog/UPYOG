package org.egov.vendor.web.models;

import lombok.Data;

import java.util.List;

@Data
public class VendorMasterSearchCriteria {
    private String vendorMasterId;
    private String tenantId;
    private String vendorId;
    private String status;
    private String vendorType;
    private String registrationNo;
    private String applicationNumber;
    private String code;
    private String name;
    private String approvalStatus;
    private List<String> reviewIds;
    private List<String> approvalStatuses;
    private String integrationMode;
    private Integer offset;
    private Integer limit;
}
