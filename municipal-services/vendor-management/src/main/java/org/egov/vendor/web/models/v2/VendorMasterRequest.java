package org.egov.vendor.web.models.v2;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.egov.common.contract.request.RequestInfo;
import org.springframework.validation.annotation.Validated;

@Validated
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class VendorMasterRequest {

    @JsonProperty("RequestInfo")
    private RequestInfo requestInfo;

    @JsonProperty("VendorMaster")
    @Valid
    private VendorMaster vendorMaster;

    @JsonProperty("action")
    private String action;

    @JsonProperty("comment")
    private String comment;

    private String requestId;

    private String pendingSnapshot;

    private String actor;

    private Long occurredAt;

    private String snapshot;

    private String requestBody;

    private Boolean sent;
}
