package org.egov.egf.web.controller.microservice.entity;

import java.util.List;

import org.egov.infra.microservice.models.ResponseInfo;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.Getter;
import lombok.Setter;

/**
 * Response envelope returned by Supplier REST {@code _create}, {@code _search}, and {@code _update} endpoints.
 */
@Getter
@Setter
public class SupplierRestResponse {

	/** Standard UPYOG response metadata mirroring the incoming {@code RequestInfo}. */
	@JsonProperty("ResponseInfo")
	private ResponseInfo responseInfo;

	/** List of matching or affected supplier records. */
	private List<SupplierContract> suppliers;

	/** Total number of suppliers included in this response. */
	private Integer totalCount;
}
