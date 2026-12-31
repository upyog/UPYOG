package org.egov.egf.web.controller.microservice.entity;

import lombok.Getter;
import lombok.Setter;

/**
 * Audit metadata DTO exposed in Contractor and Supplier REST API responses.
 */
@Getter
@Setter
public class ContractorAuditDetails {

	/** User ID of the record creator. */
	private Long createdBy;

	/** Creation timestamp in epoch milliseconds. */
	private Long createdTime;

	/** User ID of the user who last modified the record. */
	private Long lastModifiedBy;

	/** Last modification timestamp in epoch milliseconds. */
	private Long lastModifiedTime;
}
