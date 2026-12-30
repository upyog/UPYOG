package org.egov.egf.web.controller.microservice.entity;

import org.egov.infra.microservice.models.RequestInfo;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.Getter;
import lombok.Setter;

/**
 * Request envelope for the Contractor REST {@code _search} endpoint.
 */
@Getter
@Setter
public class ContractorRestSearchRequest {

	/** Standard UPYOG request metadata including {@code authToken} and {@code userInfo}. */
	@JsonProperty("RequestInfo")
	private RequestInfo requestInfo;

	/** Tenant ID scoping the search query. */
	private String tenantId;

	/** Filter and pagination criteria for the contractor search. */
	private ContractorRestSearchCriteria searchCriteria;
}
