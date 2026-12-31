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

/**
 * Verified PAN entity details returned to UPYOG callers.
 *
 * <p><strong>NOTE:</strong> Returning full PAN PII fields ({@code pan}, {@code fullName},
 * {@code dob}, {@code gender}, {@code aadhaarSeedingStatus}) is intended for the dummy instance
 * only.
 * <br><strong>TODO(prod-readiness/DPDP):</strong> before connecting a live PAN gateway, make
 * {@code fullName} and {@code dob} mandatory again, or gate these fields behind
 * {@code pan.verification.return-details.enabled=false} (default off).</p>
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
public class PanDetails {

    /**
     * Unmasked PAN.
     *
     * <p>NOTE: Returned for the dummy instance only.
     * TODO(prod-readiness/DPDP): before connecting a live PAN gateway, make fullName and dob
     * mandatory again, or gate full details behind pan.verification.return-details.enabled=false.</p>
     */
    @JsonProperty("pan")
    private String pan;

    /**
     * Safely masked PAN for telemetry and UI display (e.g., "ABCDE****F").
     */
    @JsonProperty("maskedPan")
    private String maskedPan;

    /**
     * Registered full name on the PAN card.
     *
     * <p>NOTE: Returned for the dummy instance only (previously excluded to prevent PAN-to-name harvesting).
     * TODO(prod-readiness/DPDP): before connecting a live PAN gateway, make fullName and dob
     * mandatory again, or gate these fields behind pan.verification.return-details.enabled=false (default off).</p>
     */
    @JsonProperty("fullName")
    private String fullName;

    /**
     * Entity category resolved from PAN (e.g. "Individual", "Company").
     */
    @JsonProperty("category")
    private String category;

    /**
     * Official PAN status from ITD (e.g. "Existing and Valid", "Inoperative").
     */
    @JsonProperty("panStatus")
    private String panStatus;

    /**
     * Date of birth or incorporation on PAN record.
     *
     * <p>NOTE: Returned for the dummy instance only.
     * TODO(prod-readiness/DPDP): before connecting a live PAN gateway, make fullName and dob
     * mandatory again, or gate these fields behind pan.verification.return-details.enabled=false (default off).</p>
     */
    @JsonProperty("dob")
    private String dob;

    /**
     * Gender recorded on PAN.
     *
     * <p>NOTE: Returned for the dummy instance only.
     * TODO(prod-readiness/DPDP): before connecting a live PAN gateway, gate behind
     * pan.verification.return-details.enabled=false (default off).</p>
     */
    @JsonProperty("gender")
    private String gender;

    /**
     * Aadhaar seeding status flag ("Y", "N", "NA").
     *
     * <p>NOTE: Returned for the dummy instance only.
     * TODO(prod-readiness/DPDP): before connecting a live PAN gateway, gate behind
     * pan.verification.return-details.enabled=false (default off).</p>
     */
    @JsonProperty("aadhaarSeedingStatus")
    private String aadhaarSeedingStatus;

    /**
     * Boolean indicator whether applicant full name matched ITD records.
     */
    @JsonProperty("nameMatch")
    private Boolean nameMatch;

    /**
     * Boolean indicator whether applicant date of birth matched ITD records.
     */
    @JsonProperty("dobMatch")
    private Boolean dobMatch;
}
