package org.egov.egf.web.controller.microservice.entity;

import lombok.Getter;
import lombok.Setter;

/**
 * Structured postal address DTO shared by Contractor and Supplier REST API contracts.
 */
@Getter
@Setter
public class ContractorAddressContract {

	/** Street / building / plot line 1 (mandatory for new records). */
	private String addressLine1;

	/** Optional locality / landmark line 2. */
	private String addressLine2;

	/** City, town, or village name. */
	private String city;

	/** State or Union Territory name. */
	private String state;

	/** 6-digit Indian postal PIN code. */
	private String pincode;
}
