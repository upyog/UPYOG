package org.egov.egf.web.controller.microservice.entity;

import org.egov.infra.microservice.models.RequestInfo;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.Getter;
import lombok.Setter;

/**
 * Request envelope for the Supplier REST {@code _search} endpoint.
 */
@Getter
@Setter
public class SupplierRestSearchRequest {

	/** Standard UPYOG request metadata including {@code authToken} and {@code userInfo}. */
	@JsonProperty("RequestInfo")
	private RequestInfo requestInfo;

	/** Tenant ID scoping the search query. */
	private String tenantId;

	/** Filter and pagination criteria for the supplier search. */
	private SupplierRestSearchCriteria searchCriteria;
}
