package org.egov.vendor.web.models;

import lombok.Data;

@Data
public class SearchCriteria {
    private String  vendorAdditionalDetailsId;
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