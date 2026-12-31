package org.egov.egf.web.controller.microservice.entity;

import org.egov.infra.microservice.models.RequestInfo;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.Getter;
import lombok.Setter;

/**
 * Request envelope for Supplier REST {@code _create} and {@code _update} endpoints.
 */
@Getter
@Setter
public class SupplierRestRequest {

	/** Standard UPYOG request metadata including {@code authToken} and {@code userInfo}. */
	@JsonProperty("RequestInfo")
	private RequestInfo requestInfo;

	/** Tenant ID (e.g., {@code pg.citya}) scoping the operation. */
	private String tenantId;

	/** Supplier payload to create or update. */
	private SupplierContract supplier;

	/** HRMS position ID of the Finance approver to receive the workflow task. */
	private Long approvalPosition;

	/** Optional remarks submitted alongside the workflow forward action. */
	private String approvalComent;

	/** Workflow action name (defaults to {@code "Forward"} when omitted). */
	private String workFlowAction;
}
