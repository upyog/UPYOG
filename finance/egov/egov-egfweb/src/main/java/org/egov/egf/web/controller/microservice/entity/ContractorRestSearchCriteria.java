package org.egov.egf.web.controller.microservice.entity;

import lombok.Getter;
import lombok.Setter;

/**
 * Filter and pagination criteria for the Contractor REST {@code _search} endpoint.
 */
@Getter
@Setter
public class ContractorRestSearchCriteria {

	/** Tenant ID override for the search request. */
	private String tenantId;

	/** Optional vendor type discriminator; when provided must be {@code CONTRACTOR}. */
	private String vendorType;

	/** Exact (case-insensitive) contractor code filter. */
	private String code;

	/** Case-insensitive substring filter on contractor name. */
	private String name;

	/** Exact (case-insensitive) status code filter (e.g., {@code Active}, {@code Pending Approval}). */
	private String status;

	/** Entity type filter ({@code FIRM}, {@code INDIVIDUALS}, {@code COMPANY}, {@code LLP}). */
	private String entityType;

	/** Exact (case-insensitive) GSTIN filter. */
	private String gstin;

	/** Exact (case-insensitive) PAN number filter. */
	private String panNumber;

	/** Exact mobile number filter. */
	private String mobileNumber;

	/** Epoch millis filter returning records modified on or after this timestamp. */
	private Long lastModifiedSince;

	/** Pagination offset (defaults to {@code 0}). */
	private Integer offset = 0;

	/** Maximum records to return per page (defaults to {@code 50}, capped at {@code 200}). */
	private Integer limit = 50;

	/** When {@code true}, includes pending and non-approved records when {@code approvalStatus} is omitted. */
	private Boolean includePending = Boolean.FALSE;

	/**
	 * Optional single approval status filter for frontend/Works status views:
	 * {@code PENDING} (matches {@code PENDING_CREATE} and {@code PENDING_UPDATE}),
	 * {@code APPROVED} (includes legacy {@code NULL}), or {@code REJECTED}.
	 */
	private String approvalStatus;
}
