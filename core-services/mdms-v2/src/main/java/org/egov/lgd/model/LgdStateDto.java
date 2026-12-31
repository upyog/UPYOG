package org.egov.lgd.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class LgdStateDto {

    @JsonProperty("stateCode")
    private Integer stateCode;

    @JsonProperty("stateNameEnglish")
    private String stateNameEnglish;

    @JsonProperty("stateNameLocal")
    private String stateNameLocal;

    @JsonProperty("shortName")
    private String shortName;

    @JsonProperty("census2011Code")
    private String census2011Code;

    @JsonProperty("census2001Code")
    private String census2001Code;

    @JsonProperty("effectiveDate")
    private String effectiveDate;

    @JsonProperty("lastUpdated")
    private String lastUpdated;

    @JsonProperty("majorVersion")
    private Integer majorVersion;

    @JsonProperty("minorVersion")
    private Integer minorVersion;

    @JsonProperty("stateorUt")
    private String stateorUt;

    @JsonProperty("transactionId")
    private Long transactionId;

    @JsonProperty("operationCode")
    private Integer operationCode;

    @JsonProperty("transactionDescription")
    private String transactionDescription;

    @JsonProperty("isActive")
    private Boolean isActive;
}