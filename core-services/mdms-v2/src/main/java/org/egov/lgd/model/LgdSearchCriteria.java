
package org.egov.lgd.model;

import lombok.Data;

@Data
public class LgdSearchCriteria {

    private String code;

    private Integer stateCode;

    private String localBodyTypeCode;

    private Boolean isActive;
}
