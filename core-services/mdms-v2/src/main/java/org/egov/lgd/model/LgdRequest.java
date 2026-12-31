
package org.egov.lgd.model;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import org.egov.common.contract.request.RequestInfo;

import lombok.Data;

@Data
public class LgdRequest {

    @Valid
    @NotNull
    private RequestInfo RequestInfo;

    @Valid
    private LgdSearchCriteria criteria;
}
