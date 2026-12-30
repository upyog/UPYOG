/*
 *    eGov  SmartCity eGovernance suite aims to improve the internal efficiency,transparency,
 *    accountability and the service delivery of the government  organizations.
 *
 *     Copyright (C) 2017  eGovernments Foundation
 *
 *     The updated version of eGov suite of products as by eGovernments Foundation
 *     is available at http://www.egovernments.org
 *
 *     This program is free software: you can redistribute it and/or modify
 *     it under the terms of the GNU General Public License as published by
 *     the Free Software Foundation, either version 3 of the License, or
 *     any later version.
 *
 *     This program is distributed in the hope that it will be useful,
 *     but WITHOUT ANY WARRANTY; without even the implied warranty of
 *     MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *     GNU General Public License for more details.
 *
 *     You should have received a copy of the GNU General Public License
 *     along with this program. If not, see http://www.gnu.org/licenses/ or
 *     http://www.gnu.org/licenses/gpl.html .
 *
 *     In addition to the terms of the GPL license to be adhered to in using this
 *     program, the following additional terms are to be complied with:
 *
 *         1) All versions of this program, verbatim or modified must carry this
 *            Legal Notice.
 *            Further, all user interfaces, including but not limited to citizen facing interfaces,
 *            Urban Local Bodies interfaces, dashboards, mobile applications, of the program and any
 *            derived works should carry eGovernments Foundation logo on the top right corner.
 *
 *            For the logo, please refer http://egovernments.org/html/logo/egov_logo.png.
 *            For any further queries on attribution, including queries on brand guidelines,
 *            please contact contact@egovernments.org
 *
 *         2) Any misrepresentation of the origin of the material is prohibited. It
 *            is required that all modified versions of this material be marked in
 *            reasonable ways as different from the original version.
 *
 *         3) This license does not grant any rights to any user of the program
 *            with regards to rights under trademark law for use of the trade names
 *            or trademarks of eGovernments Foundation.
 *
 *   In case of any queries, you can reach eGovernments Foundation at contact@egovernments.org.
 *
 */
package org.egov.model.masters;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotNull;

import org.egov.commons.Bank;
import org.egov.commons.EgwStatus;
import org.egov.commons.utils.EntityType;
import org.egov.enums.ContractorTypeEnum;
import org.egov.enums.VendorApprovalStatus;
import org.egov.enums.VendorCreatedSource;
import org.egov.infra.persistence.validator.annotation.OptionalPattern;
import org.egov.infra.persistence.validator.annotation.Required;
import org.egov.infra.persistence.validator.annotation.Unique;
import org.egov.infra.validation.SanitizeHtml;
import org.egov.infra.validation.regex.Constants;
import org.egov.infra.workflow.entity.StateAware;
import org.egov.utils.FinancialConstants;
import org.hibernate.validator.constraints.Length;

/**
 * JPA entity representing a Contractor master record ({@code EGF_CONTRACTOR}).
 *
 * <p>Extends {@link StateAware} so both creation ({@code PENDING_CREATE}) and modification
 * ({@code PENDING_UPDATE}) requests participate in the Finance Inbox approval workflow
 * ({@code eg_wf_states}). Legacy flat address columns ({@code correspondenceaddress} and
 * {@code paymentaddress}) are retained alongside structured address fields for backward
 * compatibility with downstream reports and subledger integrations.</p>
 */
@Entity
@Table(name = "EGF_CONTRACTOR")
@Unique(id = "id", tableName = "EGF_CONTRACTOR", columnName = { "code", "tinNumber" }, fields = { "code",
        "tinNumber" }, enableDfltMsg = true)
@SequenceGenerator(name = Contractor.SEQ_EGF_CONTRACTOR, sequenceName = Contractor.SEQ_EGF_CONTRACTOR, allocationSize = 1)
public class Contractor extends StateAware implements EntityType {

    private static final long serialVersionUID = 2507334170114202599L;

    public static final String SEQ_EGF_CONTRACTOR = "SEQ_EGF_CONTRACTOR";

    @Id
    @GeneratedValue(generator = SEQ_EGF_CONTRACTOR, strategy = GenerationType.SEQUENCE)
    private Long id;

    @NotNull
    @SanitizeHtml
    @Length(max = 50, message = "Maximum of 50 Characters allowed for Code")
    @OptionalPattern(regex = FinancialConstants.alphaNumericwithspecialchar, message = "Special Characters are not allowed in Code")
    @Column(updatable = false)
    private String code;

    @NotNull
    @SanitizeHtml
    @Required(message = "Please Enter the Name")
    @OptionalPattern(regex = FinancialConstants.alphaNumericwithspecialcharForContraWOAndSupplierName, message = "Special Characters are not allowed in Name")
    @Length(max = 100, message = "Maximum of 100 Characters allowed for Name")
    private String name;

    @NotNull
    @SanitizeHtml
    @Length(max = 250, message = "Maximum of 250 Characters allowed for Correspondence Address")
    @OptionalPattern(regex = FinancialConstants.ALPHANUMERICWITHALLSPECIALCHAR, message = "Special characters are not allowed in correspondence address")
    private String correspondenceAddress;

    @SanitizeHtml
    @Length(max = 250, message = "Maximum of 250 Characters allowed for Payment Address")
    @OptionalPattern(regex = FinancialConstants.ALPHANUMERICWITHALLSPECIALCHAR, message = "Special characters are not allowed in payment address")
    private String paymentAddress;

    @NotNull
    @SanitizeHtml
    @Length(max = 100, message = "Maximum of 100 Characters allowed for Contact Person")
    @OptionalPattern(regex = Constants.ALPHANUMERIC_WITHSPACE, message = "Special Characters are not allowed in Contact Person")
    private String contactPerson;

    @SanitizeHtml
    @OptionalPattern(regex = Constants.EMAIL, message = "Invalid Email")
    @Length(max = 100, message = "Maximum of 100 Characters allowed for Email")
    private String email;

    @SanitizeHtml
    @Length(max = 1024, message = "Maximum of 1024 Characters allowed for Narration")
    @OptionalPattern(regex = FinancialConstants.ALPHANUMERICWITHALLSPECIALCHAR, message = "Special Characters are not allowed in narration")
    private String narration;

    @SanitizeHtml
    @Length(max = 10, message = "PAN No Field length should be 10 and it should be in the format XXXXX1234X")
    @OptionalPattern(regex = Constants.PANNUMBER, message = "Enter the PAN No in correct format - XXXXX1234X")
    private String panNumber;

    @NotNull
    @SanitizeHtml
    @Length(min = 15, max = 15, message = "Maximum of 15 Characters allowed for TIN/GST No")
    @OptionalPattern(regex = Constants.ALPHANUMERIC, message = "Special Characters are not allowed in TIN/GST No")
    private String tinNumber;

    @ManyToOne
    @JoinColumn(name = "bank")
    private Bank bank;

    @SanitizeHtml
    @Length(min = 11, max = 11, message = "Maximum of 11 Characters allowed for IFSC Code")
    @OptionalPattern(regex = Constants.ALPHANUMERIC, message = "Special Characters are not allowed in IFSC Code")
    private String ifscCode;

    @SanitizeHtml
    @Length(max = 22, message = "Maximum of 22 Characters allowed for Bank Account")
    @OptionalPattern(regex = FinancialConstants.numericwithoutspecialchar, message = "Only allowed numeric in account No")
    private String bankAccount;

    @SanitizeHtml
    @NotNull
    @Length(max = 10)
    @OptionalPattern(regex = Constants.MOBILE_NUM, message = "Please enter valid mobile number")
    private String mobileNumber;

    @SanitizeHtml
    @Length(max = 21, message = "Maximum of 21 Characters allowed for Registration No")
    @OptionalPattern(regex = FinancialConstants.REGISTRATION_NO_WITH_HYPHEN, message = "Special Characters are not allowed in Registration No")
    private String registrationNumber;

    @SanitizeHtml
    @Length(max = 24, message = "Maximum of 20 Characters allowed for EPF No")
    @OptionalPattern(regex = FinancialConstants.alphaNumericwithoutspecialchar, message = "Special Characters are not allowed in EPF No")
    private String epfNumber;

    @SanitizeHtml
    @Length(max = 21, message = "Maximum of 17 Characters allowed for ESI No")
    @OptionalPattern(regex = FinancialConstants.numericwithoutspecialchar, message = "Special Characters are not allowed in ESI No")
    private String esiNumber;

    @SanitizeHtml
    @NotNull
    @Length(max = 250, message = "Maximum of 250 Characters allowed for GST Registered State")
    private String gstRegisteredState;

    @Enumerated(EnumType.STRING)
    @Column(name = "contractortype")
    private ContractorTypeEnum contractorType;

    @SanitizeHtml
    @Length(max = 250)
    @Column(name = "corr_addressline1")
    private String corrAddressLine1;

    @SanitizeHtml
    @Length(max = 250)
    @Column(name = "corr_addressline2")
    private String corrAddressLine2;

    @SanitizeHtml
    @Length(max = 100)
    @Column(name = "corr_city")
    private String corrCity;

    @SanitizeHtml
    @Length(max = 100)
    @Column(name = "corr_state")
    private String corrState;

    @SanitizeHtml
    @Length(max = 10)
    @Column(name = "corr_pincode")
    private String corrPincode;

    @SanitizeHtml
    @Length(max = 250)
    @Column(name = "perm_addressline1")
    private String permAddressLine1;

    @SanitizeHtml
    @Length(max = 250)
    @Column(name = "perm_addressline2")
    private String permAddressLine2;

    @SanitizeHtml
    @Length(max = 100)
    @Column(name = "perm_city")
    private String permCity;

    @SanitizeHtml
    @Length(max = 100)
    @Column(name = "perm_state")
    private String permState;

    @SanitizeHtml
    @Length(max = 10)
    @Column(name = "perm_pincode")
    private String permPincode;

    @Column(name = "sameascorrespondence")
    private Boolean sameAsCorrespondence = Boolean.FALSE;

    @SanitizeHtml
    @Length(max = 25)
    @Column(name = "faxnumber")
    private String faxNumber;

    @SanitizeHtml
    @Length(max = 255)
    @Column(name = "websiteurl")
    private String websiteUrl;

    @Column(name = "msme")
    private Boolean msme;

    @SanitizeHtml
    @Length(max = 50)
    @Column(name = "urnnumber")
    private String urnNumber;

    @SanitizeHtml
    @Length(max = 500)
    @Column(name = "blacklistreason")
    private String blacklistReason;

    @SanitizeHtml
    @Length(max = 100)
    @Column(name = "previousname")
    private String previousName;

    @SanitizeHtml
    @Length(max = 100)
    @Column(name = "orderreference")
    private String orderReference;

    /** Immutable origin module indicating whether the record was created via {@code FINANCE} or {@code WORKS}. */
    @Column(name = "created_source", length = 20, nullable = false, updatable = false)
    private String createdSource = VendorCreatedSource.FINANCE.name();

    @Column(name = "approval_status", length = 30)
    private String approvalStatus = VendorApprovalStatus.APPROVED.name();

    @Column(name = "pending_payload", columnDefinition = "text")
    private String pendingPayload;

    @jakarta.persistence.Transient
    private String approvalDepartment;

    @jakarta.persistence.Transient
    private String approvalComent;

    @NotNull
    @ManyToOne
    @JoinColumn(name = "status")
    private EgwStatus status;

    @Override
    public String getCode() {
        return code;
    }

    public void setCode(final String code) {
        this.code = code;
    }

    @Override
    public String getName() {
        return name;
    }

    public void setName(final String name) {
        this.name = name;
    }

    public String getCorrespondenceAddress() {
        return correspondenceAddress;
    }

    public void setCorrespondenceAddress(final String correspondenceAddress) {
        this.correspondenceAddress = correspondenceAddress;
    }

    public String getPaymentAddress() {
        return paymentAddress;
    }

    public void setPaymentAddress(final String paymentAddress) {
        this.paymentAddress = paymentAddress;
    }

    public String getContactPerson() {
        return contactPerson;
    }

    public void setContactPerson(final String contactPerson) {
        this.contactPerson = contactPerson;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(final String email) {
        this.email = email;
    }

    public String getNarration() {
        return narration;
    }

    public void setNarration(final String narration) {
        this.narration = narration;
    }

    public String getPanNumber() {
        return panNumber;
    }

    public void setPanNumber(final String panNumber) {
        this.panNumber = panNumber;
    }

    public String getTinNumber() {
        return tinNumber;
    }

    public void setTinNumber(final String tinNumber) {
        this.tinNumber = tinNumber;
    }

    public Bank getBank() {
        return bank;
    }

    public void setBank(final Bank bank) {
        this.bank = bank;
    }

    public String getIfscCode() {
        return ifscCode;
    }

    public void setIfscCode(final String ifscCode) {
        this.ifscCode = ifscCode;
    }

    public String getBankAccount() {
        return bankAccount;
    }

    public void setBankAccount(final String bankAccount) {
        this.bankAccount = bankAccount;
    }

    @Override
    public String getBankaccount() {

        return bankAccount;
    }

    @Override
    public String getBankname() {

        if (bank == null)
            return "";
        else
            return bank.getName();
    }

    @Override
    public String getIfsccode() {

        return ifscCode;
    }

    @Override
    public String getPanno() {

        return panNumber;
    }

    @Override
    public String getTinno() {

        return tinNumber;
    }

    @Override
    public String getModeofpay() {

        return null;
    }

    @Override
    public Integer getEntityId() {
        return Integer.valueOf(id.intValue());
    }

    @Override
    public String getEntityDescription() {

        return getName();
    }

    @Override
    public EgwStatus getEgwStatus() {

        return status;
    }

    public String getMobileNumber() {
        return mobileNumber;
    }

    public void setMobileNumber(final String mobileNumber) {
        this.mobileNumber = mobileNumber;
    }

    @Override
    public Long getId() {
        return id;
    }

    @Override
    public void setId(final Long id) {
        this.id = id;
    }

    public String getRegistrationNumber() {
        return registrationNumber;
    }

    public void setRegistrationNumber(final String registrationNumber) {
        this.registrationNumber = registrationNumber;
    }

    public EgwStatus getStatus() {
        return status;
    }

    public void setStatus(final EgwStatus status) {
        this.status = status;
    }

    public String getEpfNumber() {
        return epfNumber;
    }

    public void setEpfNumber(final String epfNumber) {
        this.epfNumber = epfNumber;
    }

    public String getEsiNumber() {
        return esiNumber;
    }

    public void setEsiNumber(final String esiNumber) {
        this.esiNumber = esiNumber;
    }

    public String getGstRegisteredState() {
        return gstRegisteredState;
    }

    public void setGstRegisteredState(final String gstRegisteredState) {
        this.gstRegisteredState = gstRegisteredState;
    }

    public ContractorTypeEnum getContractorType() {
        return contractorType;
    }

    public void setContractorType(ContractorTypeEnum contractorType) {
        this.contractorType = contractorType;
    }

    public String getCorrAddressLine1() {
        return corrAddressLine1;
    }

    public void setCorrAddressLine1(String corrAddressLine1) {
        this.corrAddressLine1 = corrAddressLine1;
    }

    public String getCorrAddressLine2() {
        return corrAddressLine2;
    }

    public void setCorrAddressLine2(String corrAddressLine2) {
        this.corrAddressLine2 = corrAddressLine2;
    }

    public String getCorrCity() {
        return corrCity;
    }

    public void setCorrCity(String corrCity) {
        this.corrCity = corrCity;
    }

    public String getCorrState() {
        return corrState;
    }

    public void setCorrState(String corrState) {
        this.corrState = corrState;
    }

    public String getCorrPincode() {
        return corrPincode;
    }

    public void setCorrPincode(String corrPincode) {
        this.corrPincode = corrPincode;
    }

    public String getPermAddressLine1() {
        return permAddressLine1;
    }

    public void setPermAddressLine1(String permAddressLine1) {
        this.permAddressLine1 = permAddressLine1;
    }

    public String getPermAddressLine2() {
        return permAddressLine2;
    }

    public void setPermAddressLine2(String permAddressLine2) {
        this.permAddressLine2 = permAddressLine2;
    }

    public String getPermCity() {
        return permCity;
    }

    public void setPermCity(String permCity) {
        this.permCity = permCity;
    }

    public String getPermState() {
        return permState;
    }

    public void setPermState(String permState) {
        this.permState = permState;
    }

    public String getPermPincode() {
        return permPincode;
    }

    public void setPermPincode(String permPincode) {
        this.permPincode = permPincode;
    }

    public Boolean getSameAsCorrespondence() {
        return sameAsCorrespondence;
    }

    public void setSameAsCorrespondence(Boolean sameAsCorrespondence) {
        this.sameAsCorrespondence = sameAsCorrespondence;
    }

    public String getFaxNumber() {
        return faxNumber;
    }

    public void setFaxNumber(String faxNumber) {
        this.faxNumber = faxNumber;
    }

    public String getWebsiteUrl() {
        return websiteUrl;
    }

    public void setWebsiteUrl(String websiteUrl) {
        this.websiteUrl = websiteUrl;
    }

    public Boolean getMsme() {
        return msme;
    }

    public void setMsme(Boolean msme) {
        this.msme = msme;
    }

    public String getUrnNumber() {
        return urnNumber;
    }

    public void setUrnNumber(String urnNumber) {
        this.urnNumber = urnNumber;
    }

    public String getBlacklistReason() {
        return blacklistReason;
    }

    public void setBlacklistReason(final String blacklistReason) {
        this.blacklistReason = blacklistReason;
    }

    public String getOrderReference() {
        return orderReference;
    }

    public void setOrderReference(final String orderReference) {
        this.orderReference = orderReference;
    }

    public String getPreviousName() {
        return previousName;
    }

    public void setPreviousName(final String previousName) {
        this.previousName = previousName;
    }

    /**
     * Returns the immutable creation source module ({@code FINANCE} or {@code WORKS}).
     *
     * @return creation source module name
     */
    public String getCreatedSource() {
        return createdSource;
    }

    /**
     * Sets the creation source module ({@code FINANCE} or {@code WORKS}) when creating a record.
     *
     * @param createdSource creation source module name
     */
    public void setCreatedSource(final String createdSource) {
        this.createdSource = createdSource;
    }

    public String getApprovalStatus() {
        return approvalStatus;
    }

    public void setApprovalStatus(final String approvalStatus) {
        this.approvalStatus = approvalStatus;
    }

    public String getPendingPayload() {
        return pendingPayload;
    }

    public void setPendingPayload(final String pendingPayload) {
        this.pendingPayload = pendingPayload;
    }

    public String getApprovalDepartment() {
        return approvalDepartment;
    }

    public void setApprovalDepartment(final String approvalDepartment) {
        this.approvalDepartment = approvalDepartment;
    }

    public String getApprovalComent() {
        return approvalComent;
    }

    public void setApprovalComent(final String approvalComent) {
        this.approvalComent = approvalComent;
    }

    /**
     * Returns the human-readable summary shown in the Finance Inbox "Details" column.
     *
     * @return formatted string {@code "<code> - <name>"}
     */
    @Override
    public String getStateDetails() {
        return String.format("%s - %s", code != null ? code : "", name != null ? name : "");
    }
}