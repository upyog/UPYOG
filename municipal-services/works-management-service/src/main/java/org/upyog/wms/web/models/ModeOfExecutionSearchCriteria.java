package org.upyog.wms.web.models;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Search parameters (bound from the query string). A state-level tenantId (no '.') searches all ULBs of
 * the state. Lists accept comma-separated values, e.g. componentNumbers=A,B.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ModeOfExecutionSearchCriteria {

    @NotBlank
    @Size(max = 64)
    private String tenantId;

    private List<String> ids;

    private List<String> applicationNumbers;

    private List<String> actionPlanIds;

    private List<String> actionPlanNumbers;

    private List<String> projectIds;

    private List<String> componentIds;

    private List<String> componentNumbers;

    private List<String> modesOfExecution;

    @Size(max = 16)
    private String procurementType;

    @Size(max = 16)
    private String financialYear;

    @Size(max = 64)
    private String schemeCode;

    @Size(max = 64)
    private String createdBy;

    /** createdTime range, epoch millis. */
    private Long fromDate;

    private Long toDate;

    /** createdTime | applicationNumber | modeOfExecution */
    private String sortBy;

    /** ASC | DESC */
    private String sortOrder;

    @Min(0)
    private Integer offset;

    @Min(1)
    @Max(500)
    private Integer limit;

    private Boolean withChildren;
}
