package org.egov.dx.adapter.vendor.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

/**
 * Outbound vendor DTO submitted to ECI / KYC Voter ID verification gateways.
 *
 * <p>Excludes {@code epicNumber} from {@link #toString()} to prevent PII leakage in logs.</p>
 *
 * @author UPYOG Team
 * @since 1.0.0
 */
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
@ToString(exclude = {"epicNumber"})
public class VendorVoterIdVerificationRequest {

    /** Normalized 10-character EPIC number. */
    @JsonProperty("epic_number")
    private String epicNumber;

    /** Optional elector full name forwarded for matching. */
    @JsonProperty("full_name")
    private String fullName;

    /** Optional state name forwarded to narrow search scope. */
    @JsonProperty("state")
    private String state;
}
