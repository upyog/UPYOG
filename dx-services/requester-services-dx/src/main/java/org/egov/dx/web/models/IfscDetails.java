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
 * Full bank and branch directory details resolved for an RBI IFSC code.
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
public class IfscDetails {

    /** Normalized 11-character RBI IFSC code. */
    @JsonProperty("ifsc")
    private String ifsc;

    /** Official bank name. */
    @JsonProperty("bank")
    private String bank;

    /** 4-character RBI bank identifier prefix. */
    @JsonProperty("bankCode")
    private String bankCode;

    /** Bank branch name. */
    @JsonProperty("branch")
    private String branch;

    /** Complete postal address of the branch. */
    @JsonProperty("address")
    private String address;

    /** City where the branch is located. */
    @JsonProperty("city")
    private String city;

    /** District where the branch is located. */
    @JsonProperty("district")
    private String district;

    /** State or union territory of the branch. */
    @JsonProperty("state")
    private String state;

    /** RBI clearing centre name. */
    @JsonProperty("centre")
    private String centre;

    /** 9-digit Magnetic Ink Character Recognition (MICR) code, when assigned. */
    @JsonProperty("micr")
    private String micr;

    /** Branch telephone/contact number, when available. */
    @JsonProperty("contact")
    private String contact;

    /** Flag indicating Unified Payments Interface (UPI) support. */
    @JsonProperty("upi")
    private Boolean upi;

    /** Flag indicating Real Time Gross Settlement (RTGS) support. */
    @JsonProperty("rtgs")
    private Boolean rtgs;

    /** Flag indicating National Electronic Funds Transfer (NEFT) support. */
    @JsonProperty("neft")
    private Boolean neft;

    /** Flag indicating Immediate Payment Service (IMPS) support. */
    @JsonProperty("imps")
    private Boolean imps;

    /** SWIFT BIC code, when available for international transfers. */
    @JsonProperty("swift")
    private String swift;

    /** ISO 3166-2 subdivision code for the branch location (e.g. {@code IN-DL}). */
    @JsonProperty("iso3166")
    private String iso3166;
}
