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
 * Controller response DTO for IFSC lookup endpoints in {@code requester-services-dx}.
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
public class IfscLookupResponse {

    /** Standard eGov response metadata matching the incoming {@code RequestInfo}. */
    @JsonProperty("ResponseInfo")
    private ResponseInfo responseInfo;

    /** Boolean indicator stating whether the IFSC code resolved in the directory. */
    @JsonProperty("isValid")
    private Boolean isValid;

    /** Boolean verification indicator mirroring {@link #isValid}. */
    @JsonProperty("isVerified")
    private Boolean isVerified;

    /** High-level outcome status ({@code VALID} or {@code INVALID}). */
    @JsonProperty("status")
    private String status;

    /** Human-readable result summary or failure reason. */
    @JsonProperty("message")
    private String message;

    /** Normalized 11-character IFSC code queried. */
    @JsonProperty("ifsc")
    private String ifsc;

    /** Upstream source identifier ({@code LIVE_RAZORPAY}). */
    @JsonProperty("source")
    private String source;

    /** Flag indicating whether the response originated from a mock adapter. */
    @JsonProperty("isMock")
    private Boolean isMock;

    /** Complete bank and branch metadata when resolved successfully. */
    @JsonProperty("bankDetails")
    private IfscDetails bankDetails;

    /** Error metadata returned when IFSC lookup fails or code is not found. */
    @JsonProperty("errorDetails")
    private IfscErrorDetails errorDetails;

    /**
     * Error detail payload when IFSC lookup fails or code does not exist.
     */
    @Getter
    @Setter
    @AllArgsConstructor
    @NoArgsConstructor
    @Builder
    @ToString
    @JsonIgnoreProperties(ignoreUnknown = true)
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class IfscErrorDetails {

        /** Machine-readable error code. */
        @JsonProperty("errorCode")
        private String errorCode;

        /** Human-readable error description. */
        @JsonProperty("errorMessage")
        private String errorMessage;
    }
}
