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
 * Verified Voter ID (EPIC) electoral roll details returned to UPYOG callers.
 *
 * <p><strong>TODO(prod-readiness/DPDP):</strong> before going live, trim extra elector PII fields
 * ({@code relativeName}, {@code age}, {@code gender}, {@code pollingStation}, {@code partName},
 * {@code partNumber}, and {@code fullName} — return {@code isVerified}, {@code nameMatch}, and the
 * masked EPIC by default), or role-gate them using {@code RequestInfo.userInfo} / an MDMS flag.</p>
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
public class VoterIdDetails {

    /** Masked EPIC / Voter ID representation (e.g. {@code ABC****567}). */
    @JsonProperty("maskedEpicNumber")
    private String maskedEpicNumber;

    /** Electoral roll status (e.g. {@code Active}, {@code Inactive}, {@code Deleted}). */
    @JsonProperty("status")
    private String status;

    /**
     * Registered elector full name.
     *
     * <p>TODO(prod-readiness/DPDP): before going live, trim extra elector PII (return isVerified,
     * nameMatch and the masked EPIC by default), or role-gate using RequestInfo.userInfo / an MDMS flag.</p>
     */
    @JsonProperty("fullName")
    private String fullName;

    /**
     * Registered father/mother/spouse relative name.
     *
     * <p>TODO(prod-readiness/DPDP): before going live, trim extra elector PII (return isVerified,
     * nameMatch and the masked EPIC by default), or role-gate using RequestInfo.userInfo / an MDMS flag.</p>
     */
    @JsonProperty("relativeName")
    private String relativeName;

    /** Relationship code for {@link #relativeName} (e.g. {@code F}, {@code H}, {@code M}). */
    @JsonProperty("relationType")
    private String relationType;

    /** Registered gender code (e.g. {@code M}, {@code F}, {@code O}). */
    @JsonProperty("gender")
    private String gender;

    /** Registered elector age in years. */
    @JsonProperty("age")
    private Integer age;

    /** State or union territory of the electoral roll. */
    @JsonProperty("state")
    private String state;

    /** District name of the electoral roll. */
    @JsonProperty("district")
    private String district;

    /** Assembly constituency name. */
    @JsonProperty("assemblyConstituency")
    private String assemblyConstituency;

    /** Parliamentary constituency name. */
    @JsonProperty("parliamentaryConstituency")
    private String parliamentaryConstituency;

    /** Assigned polling station name and location. */
    @JsonProperty("pollingStation")
    private String pollingStation;

    /** Electoral roll part number. */
    @JsonProperty("partNumber")
    private String partNumber;

    /** Electoral roll part name or ward. */
    @JsonProperty("partName")
    private String partName;

    /** Optional name-match indicator populated only when {@code fullName} was provided in the request. */
    @JsonProperty("nameMatch")
    private Boolean nameMatch;
}
