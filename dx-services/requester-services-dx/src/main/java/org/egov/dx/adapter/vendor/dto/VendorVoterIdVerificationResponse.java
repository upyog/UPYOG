package org.egov.dx.adapter.vendor.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

/**
 * Inbound DTO representing the response returned by an ECI / Voter ID verification gateway.
 *
 * @author UPYOG Team
 * @since 1.0.0
 */
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
@ToString
@JsonIgnoreProperties(ignoreUnknown = true)
public class VendorVoterIdVerificationResponse {

    /** Vendor status code string. */
    @JsonProperty("status_cd")
    private String statusCode;

    /** Vendor status description message. */
    @JsonProperty("status_desc")
    private String statusDesc;

    /** Elector profile details returned when the lookup succeeds. */
    @JsonProperty("data")
    private VoterData data;

    /** Error details returned when the lookup fails or record is missing. */
    @JsonProperty("error")
    private VendorError error;

    /**
     * Elector profile data payload returned by the Voter ID verification provider.
     */
    @Getter
    @Setter
    @AllArgsConstructor
    @NoArgsConstructor
    @Builder
    @ToString(exclude = {"epicNumber"})
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class VoterData {

        /** Registered EPIC number. */
        @JsonProperty("epic_number")
        private String epicNumber;

        /** Electoral roll status (e.g. {@code Active}, {@code Inactive}, {@code Deleted}). */
        @JsonProperty("status")
        private String status;

        /** Elector full name. */
        @JsonProperty("name")
        private String fullName;

        /** Registered relative (father/mother/spouse) name. */
        @JsonProperty("rln_name")
        private String relativeName;

        /** Relation code for {@link #relativeName}. */
        @JsonProperty("rln_type")
        private String relationType;

        /** Gender code. */
        @JsonProperty("gender")
        private String gender;

        /** Registered elector age. */
        @JsonProperty("age")
        private Integer age;

        /** State name. */
        @JsonProperty("state")
        private String state;

        /** District name. */
        @JsonProperty("district")
        private String district;

        /** Assembly constituency name. */
        @JsonProperty("ac_name")
        private String assemblyConstituency;

        /** Parliamentary constituency name. */
        @JsonProperty("pc_name")
        private String parliamentaryConstituency;

        /** Polling station name. */
        @JsonProperty("ps_name")
        private String pollingStation;

        /** Electoral roll part number. */
        @JsonProperty("part_number")
        private String partNumber;

        /** Electoral roll part name. */
        @JsonProperty("part_name")
        private String partName;
    }

    /**
     * Vendor error detail block.
     */
    @Getter
    @Setter
    @AllArgsConstructor
    @NoArgsConstructor
    @Builder
    @ToString
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class VendorError {

        /** Machine-readable vendor error code. */
        @JsonProperty("error_cd")
        private String errorCode;

        /** Human-readable vendor error message. */
        @JsonProperty("message")
        private String message;
    }
}
