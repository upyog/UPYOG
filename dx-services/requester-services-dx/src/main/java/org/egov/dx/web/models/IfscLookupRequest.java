package org.egov.dx.web.models;

import com.fasterxml.jackson.annotation.JsonAlias;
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
import org.egov.dx.util.IfscConstants;

/**
 * Controller request DTO for IFSC bank and branch lookup in {@code requester-services-dx}.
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
public class IfscLookupRequest {

    /**
     * Standard eGov {@link RequestInfo} header containing audit and API metadata.
     */
    @NotNull(message = IfscConstants.MSG_INVALID_REQUEST)
    @Valid
    @JsonProperty("RequestInfo")
    private RequestInfo requestInfo;

    /**
     * 11-character alphanumeric RBI IFSC code (e.g. {@code SBIN0000691}).
     * Accepts {@code ifsc}, {@code ifscCode}, or {@code ifsc_code} JSON keys.
     */
    @NotBlank(message = IfscConstants.MSG_BLANK_IFSC)
    @Pattern(regexp = IfscConstants.IFSC_INPUT_REGEX, message = IfscConstants.MSG_INVALID_FORMAT)
    @JsonProperty("ifsc")
    @JsonAlias({"ifscCode", "ifsc_code"})
    private String ifsc;

    /**
     * Optional municipal tenant identifier carried on the request envelope (currently not gated
     * via MDMS for IFSC lookups).
     *
     * <p>TODO(prod-readiness): either enforce the MDMS tenant check for IFSC (as PAN does) and
     * make {@code tenantId} mandatory, or remove this field if IFSC lookup remains tenant-agnostic.</p>
     */
    @Size(min = IfscConstants.MIN_TENANT_ID_LENGTH,
            max = IfscConstants.MAX_TENANT_ID_LENGTH,
            message = IfscConstants.MSG_INVALID_TENANT_ID_LENGTH)
    @JsonProperty("tenantId")
    private String tenantId;
}
