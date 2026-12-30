package org.egov.dx.web.models;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import org.egov.common.contract.response.ResponseInfo;

/**
 * Controller response DTO for Voter ID (EPIC) verification endpoints in {@code requester-services-dx}.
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
@JsonInclude(JsonInclude.Include.NON_NULL)
public class VoterIdVerificationResponse {

    /** Standard eGov response metadata matching the incoming {@code RequestInfo}. */
    @JsonProperty("ResponseInfo")
    private ResponseInfo responseInfo;

    /** Boolean indicator stating whether the Voter ID exists and is active. */
    @JsonProperty("isVerified")
    private Boolean isVerified;

    /** Boolean validity indicator mirroring {@link #isVerified}. */
    @JsonProperty("isValid")
    private Boolean isValid;

    /** High-level outcome status ({@code VALID} or {@code INVALID}). */
    @JsonProperty("status")
    private String status;

    /** Human-readable result description or failure message. */
    @JsonProperty("message")
    private String message;

    /** Masked EPIC / Voter ID representation for telemetry and UI display. */
    @JsonProperty("maskedEpicNumber")
    private String maskedEpicNumber;

    /** Verification source identifier ({@code MOCK} or {@code LIVE_ECI}). */
    @JsonProperty("source")
    private String source;

    /** Flag indicating whether the response originated from the mock adapter. */
    @JsonProperty("isMock")
    private Boolean isMock;

    /** Resolved electoral roll profile details when found. */
    @JsonProperty("voterDetails")
    private VoterIdDetails voterDetails;

    /** Upstream or lookup error metadata when verification fails. */
    @JsonProperty("errorDetails")
    private VoterIdErrorDetails errorDetails;

    /**
     * Error details payload returned when Voter ID verification fails or returns a gateway error.
     */
    @Getter
    @Setter
    @AllArgsConstructor
    @NoArgsConstructor
    @Builder
    @ToString
    @JsonIgnoreProperties(ignoreUnknown = true)
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class VoterIdErrorDetails {

        /** Machine-readable error code. */
        @JsonProperty("errorCode")
        private String errorCode;

        /** Human-readable error description. */
        @JsonProperty("errorMessage")
        private String errorMessage;
    }
}
