package org.egov.nationaldashboardingest.monitoring;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import lombok.ToString;
import org.egov.common.contract.request.RequestInfo;

@Data
public class MonitoringRequest {

    @ToString.Exclude
    @JsonProperty("RequestInfo")
    private RequestInfo requestInfo;

    private String date;
    private String fromDate;
    private String toDate;
    private String state;
    private String ulb;
    private String module;
    private Integer page;
    private Integer pageSize;
}