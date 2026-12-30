package org.egov.dx.web.models;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import org.egov.common.contract.request.RequestInfo;
import org.egov.dx.util.VoterIdConstants;

/**
 * Controller request DTO for Voter ID (EPIC) verification in {@code requester-services-dx}.
 *
 * <p>Excludes {@code epicNumber} from {@link #toString()} to prevent PII exposure in logs.</p>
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
public class VoterIdVerificationRequest {

    /**
     * Standard eGov {@link RequestInfo} header containing audit, auth token, and API metadata.
     */
    @NotNull(message = VoterIdConstants.MSG_INVALID_REQUEST)
    @Valid
    @JsonProperty("RequestInfo")
    private RequestInfo requestInfo;

    /**
     * 10-character alphanumeric Voter ID (EPIC) number (e.g. {@code ABC1234567}).
     */
    @NotBlank(message = VoterIdConstants.MSG_BLANK_VOTER_ID)
    @Pattern(regexp = VoterIdConstants.VOTER_ID_INPUT_REGEX, message = VoterIdConstants.MSG_INVALID_FORMAT)
    @JsonProperty("epicNumber")
    private String epicNumber;

    /**
     * Optional elector full name for optional name-matching evaluation.
     */
    @Size(max = VoterIdConstants.MAX_FULL_NAME_LENGTH, message = VoterIdConstants.MSG_FULL_NAME_TOO_LONG)
    @JsonProperty("fullName")
    private String fullName;

    /**
     * Optional state name or code to narrow electoral roll lookup.
     */
    @Size(max = VoterIdConstants.MAX_STATE_LENGTH, message = VoterIdConstants.MSG_STATE_TOO_LONG)
    @JsonProperty("state")
    private String state;

    /**
     * Optional tenant identifier for multi-tenant context and MDMS verification governance checks.
     */
    @Size(min = VoterIdConstants.MIN_TENANT_ID_LENGTH,
            max = VoterIdConstants.MAX_TENANT_ID_LENGTH,
            message = VoterIdConstants.MSG_INVALID_TENANT_ID_LENGTH)
    @JsonProperty("tenantId")
    private String tenantId;
}
