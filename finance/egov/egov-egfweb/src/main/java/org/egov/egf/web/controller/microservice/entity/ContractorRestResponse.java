package org.egov.egf.web.controller.microservice.entity;

import java.util.List;

import org.egov.infra.microservice.models.ResponseInfo;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.Getter;
import lombok.Setter;

/**
 * Response envelope returned by Contractor REST {@code _create}, {@code _search}, and {@code _update} endpoints.
 */
@Getter
@Setter
public class ContractorRestResponse {

	/** Standard UPYOG response metadata mirroring the incoming {@code RequestInfo}. */
	@JsonProperty("ResponseInfo")
	private ResponseInfo responseInfo;

	/** List of matching or affected contractor records. */
	private List<ContractorContract> contractors;

	/** Total number of contractors included in this response. */
	private Integer totalCount;
}
