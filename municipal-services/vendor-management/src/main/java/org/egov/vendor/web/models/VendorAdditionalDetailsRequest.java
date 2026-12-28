package org.egov.vendor.web.models;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.annotations.ApiModel;
import lombok.*;
import org.egov.common.contract.request.RequestInfo;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.Valid;

/**
 * Contract class to receive request. Array of items are used in case of create,
 * whereas single item is used for update
 */
@ApiModel(description = "Contract class to receive request. Array of items are used in case of create, whereas single item is used for update")
@Validated
@jakarta.annotation.Generated(value = "org.egov.codegen.SpringBootCodegen", date = "2024-04-12T12:56:34.514+05:30")
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class VendorAdditionalDetailsRequest {

    @JsonProperty("RequestInfo")
    private RequestInfo requestInfo = null;

    @JsonProperty("VendorAdditionalDetails")
    @Valid
    private VendorAdditionalDetails vendorAdditionalDetails = null;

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
