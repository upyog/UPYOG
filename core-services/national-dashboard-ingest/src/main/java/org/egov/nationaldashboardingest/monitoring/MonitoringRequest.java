package org.egov.nationaldashboardingest.monitoring;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.Setter;
import org.egov.common.contract.request.RequestInfo;

@Getter
@Setter
public class MonitoringRequest {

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
