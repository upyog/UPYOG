package org.upyog.wms.web.models;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.egov.common.contract.response.ResponseInfo;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ModeOfExecutionResponse {

    @JsonProperty("ResponseInfo")
    private ResponseInfo responseInfo;

    @JsonProperty("ModeOfExecutions")
    private List<ModeOfExecution> modeOfExecutions;

    @JsonProperty("Pagination")
    private Pagination pagination;

    @JsonProperty("Warnings")
    private List<ValidationWarning> warnings;
}
