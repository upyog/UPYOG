package org.egov.egf.web.controller.microservice.entity;

import lombok.Getter;
import lombok.Setter;

/**
 * REST API contract representing a Contractor master record exchanged between
 * UPYOG Finance and Works Management.
 */
@Getter
@Setter
public class ContractorContract {

	/** Database primary key assigned by Finance. */
	private Long id;

	/** Tenant identifier (e.g., {@code pg.citya}). */
	private String tenantId;

	/** Fixed vendor type discriminator ({@code "CONTRACTOR"}). */
	private String vendorType = "CONTRACTOR";

	/** Unique immutable contractor code. */
	private String code;

	/** Current contractor legal or trading name. */
	private String name;

	/** Immediately preceding contractor name captured automatically when {@code name} changes on update. */
	private String previousName;

	/** Entity type ({@code FIRM}, {@code INDIVIDUALS}, {@code COMPANY}, or {@code LLP}). */
	private String entityType;

	/** Registration number, CIN (Company), or LLPIN (LLP). */
	private String registrationNumber;

	/** Current {@code egw_status} code (e.g., {@code Pending Approval}, {@code Active}, {@code InActive}, {@code Blacklisted/Debarred}). */
	private String status;

	/** Indicates whether the contractor is registered as an MSME. */
	private Boolean msme;

	/** Udyam Registration Number (mandatory when {@code msme} is {@code true}). */
	private String urnNumber;

	/** Structured correspondence address. */
	private ContractorAddressContract correspondenceAddress;

	/** Flag indicating whether permanent address mirrors correspondence address. */
	private Boolean sameAsCorrespondence;

	/** Structured permanent address. */
	private ContractorAddressContract permanentAddress;

	/** Flattened correspondence address stored for legacy compatibility. */
	private String legacyCorrespondenceAddress;

	/** Flattened permanent address stored in {@code paymentaddress} for legacy compatibility. */
	private String legacyPermanentAddress;

	/** Primary contact person name. */
	private String contactPerson;

	/** 10-digit Indian mobile number. */
	private String mobileNumber;

	/** Contact email address. */
	private String email;

	/** Optional fax number. */
	private String faxNumber;

	/** Optional company/LLP website URL. */
	private String websiteUrl;

	/** Optional plain-text narration/remarks. */
	private String narration;

	/** 15-character GSTIN (mapped to {@code tinnumber}). */
	private String gstin;

	/** 10-character PAN number matching characters 3–12 of GSTIN. */
	private String panNumber;

	/** State/UT name associated with GST registration. */
	private String gstRegisteredState;

	/** Optional EPF registration number. */
	private String epfNumber;

	/** Optional ESI registration number. */
	private String esiNumber;

	/** Internal bank master ID. */
	private Integer bankId;

	/** Bank code (e.g., {@code SBI}). */
	private String bankCode;

	/** Bank display name. */
	private String bankName;

	/** 11-character bank IFSC code. */
	private String ifscCode;

	/** Bank account number. */
	private String bankAccount;

	/** Reason for blacklisting/debarment (mandatory when status is {@code Blacklisted/Debarred}). */
	private String blacklistReason;

	/** Official order reference number (mandatory when status is {@code Blacklisted/Debarred}). */
	private String orderReference;

	/** Immutable origin module ({@code FINANCE} or {@code WORKS}). */
	private String createdSource;

	/** Workflow approval status ({@code PENDING_CREATE}, {@code PENDING_UPDATE}, {@code APPROVED}, or {@code REJECTED}). */
	private String approvalStatus;

	/** Convenience flag set to {@code true} while approval is pending in Finance Inbox. */
	private Boolean approvalPending;

	/** Latest workflow comments from {@code eg_wf_states}. */
	private String approvalComments;

	/** Timestamp (epoch millis) of the latest workflow action in {@code eg_wf_states}. */
	private Long approvalActionDate;

	/** Record creation and last-modification audit details. */
	private ContractorAuditDetails auditDetails;
}
