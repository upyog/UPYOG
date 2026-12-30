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
package org.egov.egf.masters.services;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.metamodel.EntityType;
import jakarta.persistence.metamodel.Metamodel;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.commons.lang3.StringUtils;
import org.egov.commons.Accountdetailkey;
import org.egov.commons.Bank;
import org.egov.commons.EgwStatus;
import org.egov.commons.dao.EgwStatusHibernateDAO;
import org.egov.commons.service.AccountDetailKeyService;
import org.egov.commons.service.AccountdetailtypeService;
import org.egov.commons.service.EntityTypeService;
import org.egov.egf.commons.bank.service.CreateBankService;
import org.egov.egf.masters.repository.SupplierRepository;
import org.egov.enums.SupplierTypeEnum;
import org.egov.enums.VendorApprovalStatus;
import org.egov.infra.admin.master.entity.User;
import org.egov.infra.config.core.ApplicationThreadLocals;
import org.egov.infra.config.security.authentication.userdetail.CurrentUser;
import org.egov.infra.exception.ApplicationRuntimeException;
import org.egov.infra.microservice.models.Assignment;
import org.egov.infra.microservice.models.EmployeeInfo;
import org.egov.infra.microservice.models.EmployeeSearchCriteria;
import org.egov.infra.microservice.utils.MicroserviceUtils;
import org.egov.infra.security.utils.SecurityUtils;
import org.egov.infra.validation.exception.ValidationError;
import org.egov.infra.validation.exception.ValidationException;
import org.egov.infra.workflow.entity.State;
import org.egov.infra.workflow.matrix.entity.WorkFlowMatrix;
import org.egov.infra.workflow.service.SimpleWorkflowService;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.egov.model.masters.Supplier;
import org.egov.model.masters.SupplierSearchRequest;
import org.egov.pims.commons.Position;
import org.egov.utils.FinancialConstants;
import org.hibernate.Session;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Service layer for {@link Supplier} master persistence, validation, subledger key creation,
 * structured-to-legacy address composition, and Finance Inbox approval workflow transitions.
 *
 * <p>Supports both direct persistence ({@link #create(Supplier)}, {@link #update(Supplier)})
 * and workflow-gated operations ({@link #createWithWorkflow}, {@link #submitUpdateForApproval},
 * {@link #processWorkflowAction}) where {@code accountdetailkey} creation and live updates
 * are deferred until approval.</p>
 *
 * @author venki
 */

@Service
@Transactional(readOnly = true)
public class SupplierService implements EntityTypeService {

	@Autowired
	private SupplierRepository supplierRepository;

	@PersistenceContext
	private EntityManager entityManager;

	@Autowired
	private AccountDetailKeyService accountDetailKeyService;

	@Autowired
	private AccountdetailtypeService accountdetailtypeService;

	@Autowired(required = false)
	@Qualifier("workflowService")
	private SimpleWorkflowService<Supplier> supplierWorkflowService;

	@Autowired(required = false)
	private SecurityUtils securityUtils;

	@Autowired(required = false)
	private MicroserviceUtils microServiceUtil;

	@Autowired(required = false)
	private EgwStatusHibernateDAO egwStatusHibDAO;

	@Autowired(required = false)
	private CreateBankService createBankService;

	private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

	public Session getCurrentSession() {
		return entityManager.unwrap(Session.class);
	}

	public Supplier getById(final Long id) {
		return supplierRepository.findById(id).orElse(null);
	}

	@Transactional
	public Supplier create(Supplier supplier) {
		prepareSupplier(supplier);
		validateSupplier(supplier);
		setAuditDetails(supplier);
		supplier = supplierRepository.save(supplier);
		saveAccountDetailKey(supplier);
		return supplier;
	}

	@Transactional
	public Supplier update(final Supplier supplier) {
		prepareSupplier(supplier);
		validateSupplier(supplier);
		setAuditDetails(supplier);
		return supplierRepository.save(supplier);
	}

	/**
	 * Validates and persists a new supplier in {@code PENDING_CREATE} state with status
	 * {@code Pending Approval}, and starts its Finance Inbox approval workflow.
	 *
	 * <p>Subledger key ({@code accountdetailkey}) creation is deferred until approval. Any
	 * caller-selected initial status (other than {@code Pending Approval}) is preserved in
	 * {@code pending_payload} and restored upon approval.</p>
	 *
	 * @param supplier new supplier entity to persist
	 * @param approvalPosition HRMS position ID of the approver
	 * @param approvalComent optional submission comments
	 * @param workFlowAction workflow action name (typically {@code "Forward"})
	 * @return saved supplier with initialized workflow state
	 */
	@Transactional
	public Supplier createWithWorkflow(Supplier supplier, final Long approvalPosition,
			final String approvalComent, final String workFlowAction) {
		prepareSupplier(supplier);
		validateSupplier(supplier);
		setAuditDetails(supplier);
		supplier.setApprovalStatus(VendorApprovalStatus.PENDING_CREATE.name());
		final String requestedPayload = supplier.getStatus() != null
				&& !"Pending Approval".equalsIgnoreCase(supplier.getStatus().getCode())
						? serializePendingPayload(supplier)
						: null;
		supplier.setPendingPayload(requestedPayload);
		if (egwStatusHibDAO != null) {
			final EgwStatus pendingStatus = egwStatusHibDAO.getStatusByModuleAndCode(
					FinancialConstants.STATUS_MODULE_NAME_SUPPLIER, "Pending Approval");
			if (pendingStatus != null) {
				supplier.setStatus(pendingStatus);
			}
		}
		supplier = supplierRepository.save(supplier);
		transitionWorkflow(supplier, approvalPosition, approvalComent, workFlowAction);
		return supplierRepository.save(supplier);
	}

	/**
	 * Validates and stages proposed modifications for an approved supplier inside {@code pending_payload},
	 * then forwards a {@code PENDING_UPDATE} workflow item to the Finance Inbox.
	 *
	 * <p>Refreshes the managed {@code existing} entity after serializing the payload so Hibernate
	 * dirty-checking never flushes unapproved edits onto live columns before approval.</p>
	 *
	 * @param existing currently persisted approved supplier
	 * @param updatedData proposed updated supplier fields
	 * @param approvalPosition HRMS position ID of the approver
	 * @param approvalComent optional submission comments
	 * @param workFlowAction workflow action name (typically {@code "Forward"})
	 * @return saved supplier with {@code approvalStatus = PENDING_UPDATE} and live fields untouched
	 */
	@Transactional
	public Supplier submitUpdateForApproval(final Supplier existing, final Supplier updatedData,
			final Long approvalPosition, final String approvalComent, final String workFlowAction) {
		prepareSupplier(updatedData);
		validateSupplier(updatedData);
		final String payload = serializePendingPayload(updatedData);
		// Prevent Hibernate dirty-checking from flushing form-bound changes onto live columns
		// (e.g. when Spring Data DomainClassConverter binds directly onto the managed entity).
		if (entityManager != null && entityManager.contains(existing)) {
			entityManager.refresh(existing);
		}
		existing.setPendingPayload(payload);
		existing.setApprovalStatus(VendorApprovalStatus.PENDING_UPDATE.name());
		setAuditDetails(existing);
		transitionWorkflow(existing, approvalPosition, approvalComent, workFlowAction);
		return supplierRepository.save(existing);
	}

	/**
	 * Processes a workflow action ({@code Approve}, {@code Cancel}, {@code Reject}, or resubmission
	 * {@code Forward}) on a supplier workflow item.
	 *
	 * <p>Validates both the allowed state transition and that the current user owns the active
	 * workflow task before mutating state. On {@code Approve}: applies staged
	 * {@code pending_payload} for {@code PENDING_UPDATE}, or restores the originally requested
	 * status (falling back to {@code Active}) and creates the {@code accountdetailkey} for
	 * {@code PENDING_CREATE}; clears {@code pending_payload}, sets {@code approvalStatus = APPROVED},
	 * and ends the workflow.</p>
	 *
	 * @param id supplier primary key
	 * @param formSubmission optional form payload (used during resubmission after rejection)
	 * @param approvalPosition next owner HRMS position ID (if forwarding)
	 * @param approvalComent approver/actor comments recorded in workflow state
	 * @param workFlowAction workflow button action
	 * @return updated supplier, or {@code null} if not found
	 */
	@Transactional
	public Supplier processWorkflowAction(final Long id, final Supplier formSubmission,
			final Long approvalPosition, final String approvalComent, final String workFlowAction) {
		final Supplier supplier = getById(id);
		if (supplier == null) {
			return null;
		}
		validateWorkflowStateTransition(supplier.getApprovalStatus(), workFlowAction);
		validateCurrentUserIsOwner(supplier.getState());
		if (FinancialConstants.BUTTONAPPROVE.equalsIgnoreCase(workFlowAction)) {
			if (VendorApprovalStatus.PENDING_UPDATE.name().equals(supplier.getApprovalStatus())
					&& StringUtils.isNotBlank(supplier.getPendingPayload())) {
				applyPendingPayload(supplier, supplier.getPendingPayload());
			} else {
				if (StringUtils.isNotBlank(supplier.getPendingPayload())) {
					final Supplier requested = deserializePendingPayload(supplier.getPendingPayload());
					if (requested != null && requested.getStatus() != null
							&& !"Pending Approval".equalsIgnoreCase(requested.getStatus().getCode())) {
						supplier.setStatus(requested.getStatus());
					}
				}
				if (supplier.getStatus() == null
						|| "Pending Approval".equalsIgnoreCase(supplier.getStatus().getCode())) {
					if (egwStatusHibDAO != null) {
						final EgwStatus activeStatus = egwStatusHibDAO.getStatusByModuleAndCode(
								FinancialConstants.STATUS_MODULE_NAME_SUPPLIER, "Active");
						if (activeStatus != null) {
							supplier.setStatus(activeStatus);
						}
					}
				}
				saveAccountDetailKey(supplier);
			}
			supplier.setPendingPayload(null);
			supplier.setApprovalStatus(VendorApprovalStatus.APPROVED.name());
			populateLegacyAddresses(supplier);
			setAuditDetails(supplier);
			transitionWorkflow(supplier, approvalPosition, approvalComent, workFlowAction);
			return supplierRepository.save(supplier);
		}

		if (FinancialConstants.BUTTONCANCEL.equalsIgnoreCase(workFlowAction)) {
			if (VendorApprovalStatus.PENDING_UPDATE.name().equals(supplier.getApprovalStatus())) {
				supplier.setPendingPayload(null);
				supplier.setApprovalStatus(VendorApprovalStatus.APPROVED.name());
			} else {
				supplier.setApprovalStatus("CANCELLED");
			}
			setAuditDetails(supplier);
			transitionWorkflow(supplier, approvalPosition, approvalComent, workFlowAction);
			return supplierRepository.save(supplier);
		}

		if (FinancialConstants.BUTTONREJECT.equalsIgnoreCase(workFlowAction)) {
			supplier.setApprovalStatus(VendorApprovalStatus.REJECTED.name());
			setAuditDetails(supplier);
			transitionWorkflow(supplier, approvalPosition, approvalComent, workFlowAction);
			return supplierRepository.save(supplier);
		}

		// Forward (resubmission after rejection)
		if (formSubmission != null) {
			prepareSupplier(formSubmission);
			validateSupplier(formSubmission);
			if (StringUtils.isNotBlank(supplier.getPendingPayload())) {
				supplier.setPendingPayload(serializePendingPayload(formSubmission));
				supplier.setApprovalStatus(VendorApprovalStatus.PENDING_UPDATE.name());
			} else {
				applySupplierFields(supplier, formSubmission);
				supplier.setApprovalStatus(VendorApprovalStatus.PENDING_CREATE.name());
			}
		}
		setAuditDetails(supplier);
		transitionWorkflow(supplier, approvalPosition, approvalComent, workFlowAction);
		return supplierRepository.save(supplier);
	}

	private void transitionWorkflow(final Supplier supplier, final Long approvalPosition,
			final String approvalComent, final String workFlowAction) {
		if (supplierWorkflowService == null || securityUtils == null) {
			throw new ApplicationRuntimeException("Workflow service or security context is not configured.");
		}
		final User user = securityUtils.getCurrentUser();
		final String senderName = user != null ? user.getUsername() + "::" + user.getName() : "SYSTEM";
		final String natureOfTask = "Supplier Master";

		if (FinancialConstants.BUTTONREJECT.equalsIgnoreCase(workFlowAction)) {
			final Position creatorPos = getCreatorPosition(supplier.getCreatedBy());
			supplier.transition().progressWithStateCopy()
					.withSenderName(senderName)
					.withComments(approvalComent)
					.withStateValue(FinancialConstants.WORKFLOW_STATE_REJECTED)
					.withDateInfo(new Date())
					.withOwner(creatorPos)
					.withNextAction("")
					.withNatureOfTask(natureOfTask);
			return;
		}

		if (FinancialConstants.BUTTONCANCEL.equalsIgnoreCase(workFlowAction)) {
			supplier.transition().end()
					.withSenderName(senderName)
					.withComments(approvalComent)
					.withStateValue(FinancialConstants.WORKFLOW_STATE_CANCELLED)
					.withDateInfo(new Date())
					.withNextAction("")
					.withNatureOfTask(natureOfTask);
			return;
		}

		final String currState = supplier.getState() != null && supplier.getCurrentState() != null
				&& !supplier.transitionCompleted() ? supplier.getCurrentState().getValue() : "";
		final WorkFlowMatrix wfmatrix = supplierWorkflowService.getWfMatrix(
				supplier.getStateType(), null, null, null, currState, null);
		final String nextState = wfmatrix != null && wfmatrix.getNextState() != null ? wfmatrix.getNextState()
				: (FinancialConstants.BUTTONAPPROVE.equalsIgnoreCase(workFlowAction) ? "END" : "Created");
		final String nextAction = wfmatrix != null && wfmatrix.getNextAction() != null ? wfmatrix.getNextAction()
				: (FinancialConstants.BUTTONAPPROVE.equalsIgnoreCase(workFlowAction) ? "END" : "Approval Pending");

		if (FinancialConstants.BUTTONAPPROVE.equalsIgnoreCase(workFlowAction)) {
			supplier.transition().end()
					.withSenderName(senderName)
					.withComments(approvalComent)
					.withStateValue(nextState)
					.withDateInfo(new Date())
					.withNextAction(nextAction)
					.withNatureOfTask(natureOfTask);
			return;
		}

		if (approvalPosition == null || approvalPosition <= 0) {
			throw new ApplicationRuntimeException(
					"approvalPosition is mandatory to route workflow to an approver inbox.");
		}
		final Position ownerPos = new Position();
		ownerPos.setId(approvalPosition);

		if (supplier.getState() == null) {
			supplier.transition().start()
					.withSenderName(senderName)
					.withComments(approvalComent)
					.withStateValue(nextState)
					.withDateInfo(new Date())
					.withOwner(ownerPos)
					.withNextAction(nextAction)
					.withNatureOfTask(natureOfTask)
					.withCreatedBy(user != null ? user.getId() : ApplicationThreadLocals.getUserId())
					.withtLastModifiedBy(user != null ? user.getId() : ApplicationThreadLocals.getUserId());
		} else if (supplier.transitionCompleted()) {
			supplier.transition().startNext()
					.withSenderName(senderName)
					.withComments(approvalComent)
					.withStateValue(nextState)
					.withDateInfo(new Date())
					.withOwner(ownerPos)
					.withNextAction(nextAction)
					.withNatureOfTask(natureOfTask)
					.withCreatedBy(user != null ? user.getId() : ApplicationThreadLocals.getUserId())
					.withtLastModifiedBy(user != null ? user.getId() : ApplicationThreadLocals.getUserId());
		} else {
			supplier.transition().progressWithStateCopy()
					.withSenderName(senderName)
					.withComments(approvalComent)
					.withStateValue(nextState)
					.withDateInfo(new Date())
					.withOwner(ownerPos)
					.withNextAction(nextAction)
					.withNatureOfTask(natureOfTask);
		}
	}

	private void validateWorkflowStateTransition(final String currentStatus, final String workFlowAction) {
		if (FinancialConstants.BUTTONAPPROVE.equalsIgnoreCase(workFlowAction)
				|| FinancialConstants.BUTTONREJECT.equalsIgnoreCase(workFlowAction)) {
			if (!VendorApprovalStatus.isPending(currentStatus)) {
				throw new ApplicationRuntimeException(
						"Action " + workFlowAction + " is only allowed when status is pending approval.");
			}
		} else if (FinancialConstants.BUTTONCANCEL.equalsIgnoreCase(workFlowAction)) {
			if (!VendorApprovalStatus.isPending(currentStatus)
					&& !VendorApprovalStatus.REJECTED.name().equalsIgnoreCase(currentStatus)) {
				throw new ApplicationRuntimeException(
						"Cancel is only allowed when status is pending approval or rejected.");
			}
		} else if (!VendorApprovalStatus.REJECTED.name().equalsIgnoreCase(currentStatus)) {
			throw new ApplicationRuntimeException(
					"Forward resubmission is only allowed when status is rejected.");
		}
	}

	private void validateCurrentUserIsOwner(final State state) {
		if (state == null || state.getOwnerPosition() == null || microServiceUtil == null) {
			return;
		}
		final List<Long> currentPositions = resolveCurrentUserPositionIds();
		if (!currentPositions.contains(state.getOwnerPosition())) {
			throw new ApplicationRuntimeException(
					"Unauthorized workflow action: task is not assigned to the current user.");
		}
	}

	private List<Long> resolveCurrentUserPositionIds() {
		final List<Long> positions = new ArrayList<>();
		final Long empId = ApplicationThreadLocals.getUserId();
		List<EmployeeInfo> employs = empId != null ? microServiceUtil.getEmployee(empId, null, null, null) : null;
		if (employs == null || employs.isEmpty()) {
			final Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
			final Object principal = authentication != null ? authentication.getPrincipal() : null;
			if (principal instanceof CurrentUser) {
				final String username = ((CurrentUser) principal).getUsername();
				if (StringUtils.isNotBlank(username)) {
					employs = microServiceUtil.getEmployeeBySearchCriteria(
							EmployeeSearchCriteria.builder()
									.codes(Collections.singletonList(username))
									.build());
				}
			}
		}
		if (employs != null) {
			for (final EmployeeInfo emp : employs) {
				if (emp != null && emp.getAssignments() != null) {
					for (final Assignment assignment : emp.getAssignments()) {
						if (assignment != null && assignment.getPosition() != null) {
							positions.add(assignment.getPosition());
						}
					}
				}
			}
		}
		return positions;
	}

	private Position getCreatorPosition(final Long userId) {
		if (microServiceUtil == null || userId == null) {
			return null;
		}
		final List<EmployeeInfo> emplist = microServiceUtil.getEmployee(userId, null, null, null);
		if (emplist != null && !emplist.isEmpty() && emplist.get(0).getAssignments() != null
				&& !emplist.get(0).getAssignments().isEmpty()) {
			final Position position = new Position();
			position.setId(emplist.get(0).getAssignments().get(0).getPosition());
			return position;
		}
		return null;
	}

	public String serializePendingPayload(final Supplier s) {
		try {
			final Map<String, Object> map = new LinkedHashMap<>();
			map.put("name", s.getName());
			map.put("previousName", s.getPreviousName());
			map.put("supplierType", s.getSupplierType() != null ? s.getSupplierType().name() : null);
			map.put("registrationNumber", s.getRegistrationNumber());
			map.put("statusId", s.getStatus() != null ? s.getStatus().getId() : null);
			map.put("msme", s.getMsme());
			map.put("urnNumber", s.getUrnNumber());
			map.put("blacklistReason", s.getBlacklistReason());
			map.put("orderReference", s.getOrderReference());
			map.put("corrAddressLine1", s.getCorrAddressLine1());
			map.put("corrAddressLine2", s.getCorrAddressLine2());
			map.put("corrCity", s.getCorrCity());
			map.put("corrState", s.getCorrState());
			map.put("corrPincode", s.getCorrPincode());
			map.put("sameAsCorrespondence", s.getSameAsCorrespondence());
			map.put("permAddressLine1", s.getPermAddressLine1());
			map.put("permAddressLine2", s.getPermAddressLine2());
			map.put("permCity", s.getPermCity());
			map.put("permState", s.getPermState());
			map.put("permPincode", s.getPermPincode());
			map.put("correspondenceAddress", s.getCorrespondenceAddress());
			map.put("paymentAddress", s.getPaymentAddress());
			map.put("contactPerson", s.getContactPerson());
			map.put("mobileNumber", s.getMobileNumber());
			map.put("email", s.getEmail());
			map.put("faxNumber", s.getFaxNumber());
			map.put("websiteUrl", s.getWebsiteUrl());
			map.put("narration", s.getNarration());
			map.put("tinNumber", s.getTinNumber());
			map.put("panNumber", s.getPanNumber());
			map.put("gstRegisteredState", s.getGstRegisteredState());
			map.put("epfNumber", s.getEpfNumber());
			map.put("esiNumber", s.getEsiNumber());
			map.put("bankId", s.getBank() != null ? s.getBank().getId() : null);
			map.put("ifscCode", s.getIfscCode());
			map.put("bankAccount", s.getBankAccount());
			return OBJECT_MAPPER.writeValueAsString(map);
		} catch (final Exception e) {
			throw new IllegalStateException("Failed to serialize pending Supplier payload", e);
		}
	}

	@SuppressWarnings("unchecked")
	public Supplier deserializePendingPayload(final String json) {
		if (StringUtils.isBlank(json)) {
			return null;
		}
		try {
			final Map<String, Object> map = OBJECT_MAPPER.readValue(json, Map.class);
			final Supplier s = new Supplier();
			s.setName((String) map.get("name"));
			s.setPreviousName((String) map.get("previousName"));
			final String typeStr = (String) map.get("supplierType");
			if (StringUtils.isNotBlank(typeStr)) {
				s.setSupplierType(SupplierTypeEnum.valueOf(typeStr));
			}
			s.setRegistrationNumber((String) map.get("registrationNumber"));
			if (map.get("statusId") != null && egwStatusHibDAO != null) {
				final Integer statusId = ((Number) map.get("statusId")).intValue();
				s.setStatus(egwStatusHibDAO.findById(statusId, false));
			}
			s.setMsme((Boolean) map.get("msme"));
			s.setUrnNumber((String) map.get("urnNumber"));
			s.setBlacklistReason((String) map.get("blacklistReason"));
			s.setOrderReference((String) map.get("orderReference"));
			s.setCorrAddressLine1((String) map.get("corrAddressLine1"));
			s.setCorrAddressLine2((String) map.get("corrAddressLine2"));
			s.setCorrCity((String) map.get("corrCity"));
			s.setCorrState((String) map.get("corrState"));
			s.setCorrPincode((String) map.get("corrPincode"));
			s.setSameAsCorrespondence((Boolean) map.get("sameAsCorrespondence"));
			s.setPermAddressLine1((String) map.get("permAddressLine1"));
			s.setPermAddressLine2((String) map.get("permAddressLine2"));
			s.setPermCity((String) map.get("permCity"));
			s.setPermState((String) map.get("permState"));
			s.setPermPincode((String) map.get("permPincode"));
			s.setCorrespondenceAddress((String) map.get("correspondenceAddress"));
			s.setPaymentAddress((String) map.get("paymentAddress"));
			s.setContactPerson((String) map.get("contactPerson"));
			s.setMobileNumber((String) map.get("mobileNumber"));
			s.setEmail((String) map.get("email"));
			s.setFaxNumber((String) map.get("faxNumber"));
			s.setWebsiteUrl((String) map.get("websiteUrl"));
			s.setNarration((String) map.get("narration"));
			s.setTinNumber((String) map.get("tinNumber"));
			s.setPanNumber((String) map.get("panNumber"));
			s.setGstRegisteredState((String) map.get("gstRegisteredState"));
			s.setEpfNumber((String) map.get("epfNumber"));
			s.setEsiNumber((String) map.get("esiNumber"));
			if (map.get("bankId") != null && createBankService != null) {
				final Integer bankId = ((Number) map.get("bankId")).intValue();
				final Bank bank = createBankService.getById(bankId);
				s.setBank(bank);
			}
			s.setIfscCode((String) map.get("ifscCode"));
			s.setBankAccount((String) map.get("bankAccount"));
			return s;
		} catch (final Exception e) {
			throw new IllegalStateException("Failed to deserialize pending Supplier payload", e);
		}
	}

	private void applyPendingPayload(final Supplier target, final String json) {
		final Supplier staged = deserializePendingPayload(json);
		if (staged != null) {
			applySupplierFields(target, staged);
		}
	}

	private void applySupplierFields(final Supplier target, final Supplier src) {
		target.setName(src.getName());
		target.setPreviousName(src.getPreviousName());
		target.setSupplierType(src.getSupplierType());
		target.setRegistrationNumber(src.getRegistrationNumber());
		if (src.getStatus() != null) {
			target.setStatus(src.getStatus());
		}
		target.setMsme(src.getMsme());
		target.setUrnNumber(src.getUrnNumber());
		target.setBlacklistReason(src.getBlacklistReason());
		target.setOrderReference(src.getOrderReference());
		target.setCorrAddressLine1(src.getCorrAddressLine1());
		target.setCorrAddressLine2(src.getCorrAddressLine2());
		target.setCorrCity(src.getCorrCity());
		target.setCorrState(src.getCorrState());
		target.setCorrPincode(src.getCorrPincode());
		target.setSameAsCorrespondence(src.getSameAsCorrespondence());
		target.setPermAddressLine1(src.getPermAddressLine1());
		target.setPermAddressLine2(src.getPermAddressLine2());
		target.setPermCity(src.getPermCity());
		target.setPermState(src.getPermState());
		target.setPermPincode(src.getPermPincode());
		if (StringUtils.isNotBlank(src.getCorrespondenceAddress())) {
			target.setCorrespondenceAddress(src.getCorrespondenceAddress());
		}
		if (StringUtils.isNotBlank(src.getPaymentAddress())) {
			target.setPaymentAddress(src.getPaymentAddress());
		}
		target.setContactPerson(src.getContactPerson());
		target.setMobileNumber(src.getMobileNumber());
		target.setEmail(src.getEmail());
		target.setFaxNumber(src.getFaxNumber());
		target.setWebsiteUrl(src.getWebsiteUrl());
		target.setNarration(src.getNarration());
		target.setTinNumber(src.getTinNumber());
		target.setPanNumber(src.getPanNumber());
		target.setGstRegisteredState(src.getGstRegisteredState());
		target.setEpfNumber(src.getEpfNumber());
		target.setEsiNumber(src.getEsiNumber());
		target.setBank(src.getBank());
		target.setIfscCode(src.getIfscCode());
		target.setBankAccount(src.getBankAccount());
	}

	public void prepareSupplier(final Supplier supplier) {
		if (Boolean.TRUE.equals(supplier.getSameAsCorrespondence())
				&& hasAnyAddressPart(supplier.getCorrAddressLine1(), supplier.getCorrAddressLine2(),
						supplier.getCorrCity(), supplier.getCorrState(), supplier.getCorrPincode())) {
			supplier.setPermAddressLine1(supplier.getCorrAddressLine1());
			supplier.setPermAddressLine2(supplier.getCorrAddressLine2());
			supplier.setPermCity(supplier.getCorrCity());
			supplier.setPermState(supplier.getCorrState());
			supplier.setPermPincode(supplier.getCorrPincode());
		}
		if (StringUtils.isNotBlank(supplier.getCode())) {
			supplier.setCode(supplier.getCode().trim());
		}
		if (StringUtils.isNotBlank(supplier.getTinNumber())) {
			supplier.setTinNumber(supplier.getTinNumber().trim().toUpperCase());
		}
		if (StringUtils.isNotBlank(supplier.getPanNumber())) {
			supplier.setPanNumber(supplier.getPanNumber().trim().toUpperCase());
		}
		if (StringUtils.isNotBlank(supplier.getGstRegisteredState())) {
			supplier.setGstRegisteredState(supplier.getGstRegisteredState().trim().toUpperCase());
		}
		if (StringUtils.isNotBlank(supplier.getIfscCode())) {
			supplier.setIfscCode(supplier.getIfscCode().trim().toUpperCase());
		}
		if (StringUtils.isNotBlank(supplier.getRegistrationNumber())) {
			supplier.setRegistrationNumber(supplier.getRegistrationNumber().trim().toUpperCase());
		}
		if (!Boolean.TRUE.equals(supplier.getMsme())) {
			supplier.setUrnNumber(null);
		} else if (StringUtils.isNotBlank(supplier.getUrnNumber())) {
			supplier.setUrnNumber(supplier.getUrnNumber().trim().toUpperCase());
		}
		populateLegacyAddresses(supplier);
	}

	/**
	 * Composes legacy flat address columns from structured address fields when present,
	 * preserving existing legacy addresses when structured fields are empty.
	 */
	public void populateLegacyAddresses(final Supplier supplier) {
		final String formattedCorr = formatStructuredAddress(
				supplier.getCorrAddressLine1(), supplier.getCorrAddressLine2(),
				supplier.getCorrCity(), supplier.getCorrState(), supplier.getCorrPincode());
		if (!formattedCorr.isEmpty()) {
			supplier.setCorrespondenceAddress(formattedCorr);
		}
		final String formattedPerm = formatStructuredAddress(
				supplier.getPermAddressLine1(), supplier.getPermAddressLine2(),
				supplier.getPermCity(), supplier.getPermState(), supplier.getPermPincode());
		if (!formattedPerm.isEmpty()) {
			supplier.setPaymentAddress(formattedPerm);
		}
	}

	private boolean hasAnyAddressPart(final String line1, final String line2, final String city,
			final String state, final String pincode) {
		return StringUtils.isNotBlank(line1) || StringUtils.isNotBlank(line2)
				|| StringUtils.isNotBlank(city) || StringUtils.isNotBlank(state)
				|| StringUtils.isNotBlank(pincode);
	}

	private String formatStructuredAddress(final String line1, final String line2, final String city,
			final String state, final String pincode) {
		final List<String> parts = new ArrayList<>();
		if (StringUtils.isNotBlank(line1)) {
			parts.add(line1.trim());
		}
		if (StringUtils.isNotBlank(line2)) {
			parts.add(line2.trim());
		}
		if (StringUtils.isNotBlank(city)) {
			parts.add(city.trim());
		}
		if (StringUtils.isNotBlank(state)) {
			parts.add(state.trim());
		}
		if (StringUtils.isNotBlank(pincode)) {
			parts.add(pincode.trim());
		}
		final String joined = String.join(", ", parts);
		return joined.length() > 250 ? joined.substring(0, 250) : joined;
	}

	/**
	 * Validates supplier business rules including duplicate code/GSTIN checks (excluding self on update),
	 * entity-type registration rules, and conditional MSME/URN validation.
	 *
	 * @param supplier supplier entity to validate
	 * @throws ValidationException if one or more validation rules fail
	 */
	public void validateSupplier(final Supplier supplier) {
		final List<ValidationError> errors = new ArrayList<>();

		if (StringUtils.isNotBlank(supplier.getCode())) {
			final boolean duplicateCode = supplier.getId() == null
					? supplierRepository.existsByCodeIgnoreCase(supplier.getCode())
					: supplierRepository.existsByCodeIgnoreCaseAndIdNot(supplier.getCode(), supplier.getId());
			if (duplicateCode) {
				errors.add(new ValidationError("code", "Supplier Code already exists: " + supplier.getCode()));
			}
		}

		if (isNonPlaceholderGstin(supplier.getTinNumber())) {
			final boolean duplicateTin = supplier.getId() == null
					? supplierRepository.existsByTinNumberIgnoreCase(supplier.getTinNumber())
					: supplierRepository.existsByTinNumberIgnoreCaseAndIdNot(supplier.getTinNumber(), supplier.getId());
			if (duplicateTin) {
				errors.add(new ValidationError("tinNumber", "GSTIN already exists: " + supplier.getTinNumber()));
			}
		}

		final SupplierTypeEnum type = supplier.getSupplierType();
		if (type == SupplierTypeEnum.INDIVIDUALS) {
			supplier.setRegistrationNumber(null);
			supplier.setWebsiteUrl(null);
		} else if (type == SupplierTypeEnum.FIRM) {
			supplier.setWebsiteUrl(null);
			if (StringUtils.isBlank(supplier.getRegistrationNumber())) {
				errors.add(new ValidationError("registrationNumber", "Registration No is mandatory for Firm"));
			}
		} else if (type == SupplierTypeEnum.COMPANY) {
			if (StringUtils.isBlank(supplier.getRegistrationNumber())) {
				errors.add(new ValidationError("registrationNumber", "CIN is mandatory for Company"));
			} else if (!supplier.getRegistrationNumber().matches(FinancialConstants.CIN_REGEX)) {
				errors.add(new ValidationError("registrationNumber",
						"Enter valid 21-character CIN (e.g. U45200MH2010PTC012345)"));
			}
		} else if (type == SupplierTypeEnum.LLP) {
			if (StringUtils.isBlank(supplier.getRegistrationNumber())) {
				errors.add(new ValidationError("registrationNumber", "LLPIN is mandatory for LLP"));
			} else if (!supplier.getRegistrationNumber().matches(FinancialConstants.LLPIN_REGEX)) {
				errors.add(new ValidationError("registrationNumber", "Enter valid LLPIN (e.g. AAB-1234)"));
			}
		}

		if (Boolean.TRUE.equals(supplier.getMsme()) && StringUtils.isBlank(supplier.getUrnNumber())) {
			errors.add(new ValidationError("urnNumber", "Enter URN is mandatory when MSME is Yes"));
		}

		if (!errors.isEmpty()) {
			throw new ValidationException(errors);
		}
	}

	private boolean isNonPlaceholderGstin(final String tinNumber) {
		return StringUtils.isNotBlank(tinNumber) && !"NIL".equalsIgnoreCase(tinNumber.trim());
	}

	@Transactional
	public void saveAccountDetailKey(Supplier supplier) {

		Accountdetailkey accountdetailkey = new Accountdetailkey();
		accountdetailkey.setDetailkey(supplier.getId().intValue());
		accountdetailkey.setDetailname(supplier.getName());
		accountdetailkey.setAccountdetailtype(accountdetailtypeService.findByName(supplier.getClass().getSimpleName()));
		accountdetailkey.setGroupid(1);
		accountDetailKeyService.create(accountdetailkey);
	}

	private void setAuditDetails(Supplier supplier) {
		if (supplier.getId() == null) {
			supplier.setCreatedDate(new Date());
			supplier.setCreatedBy(ApplicationThreadLocals.getUserId());
		}
		supplier.setLastModifiedDate(new Date());
		supplier.setLastModifiedBy(ApplicationThreadLocals.getUserId());
	}

	public List<Supplier> search(final SupplierSearchRequest supplierSearchRequest) {
		final CriteriaBuilder cb = entityManager.getCriteriaBuilder();
		final CriteriaQuery<Supplier> createQuery = cb.createQuery(Supplier.class);
		final Root<Supplier> suppliers = createQuery.from(Supplier.class);
		createQuery.select(suppliers);
		final Metamodel m = entityManager.getMetamodel();
		final EntityType<Supplier> supplierEntityType = m.entity(Supplier.class);

		final List<Predicate> predicates = new ArrayList<>();
		if (supplierSearchRequest.getName() != null) {
			final String name = "%" + supplierSearchRequest.getName().toLowerCase() + "%";
			predicates.add(cb.isNotNull(suppliers.get("name")));
			predicates.add(cb.like(
					cb.lower(suppliers.get(supplierEntityType.getDeclaredSingularAttribute("name", String.class))),
					name));
		}
		if (supplierSearchRequest.getCode() != null) {
			final String code = "%" + supplierSearchRequest.getCode().toLowerCase() + "%";
			predicates.add(cb.isNotNull(suppliers.get("code")));
			predicates.add(cb.like(
					cb.lower(suppliers.get(supplierEntityType.getDeclaredSingularAttribute("code", String.class))),
					code));
		}

		createQuery.where(predicates.toArray(new Predicate[] {}));
		createQuery.orderBy(cb.asc(suppliers.get("name")));
		final TypedQuery<Supplier> query = entityManager.createQuery(createQuery);
		return query.getResultList();

	}

	public List<Supplier> getAllActiveSuppliers() {
		return supplierRepository.findByStatus();
	}

	@Override
	public List<? extends org.egov.commons.utils.EntityType> getAllActiveEntities(Integer accountDetailTypeId) {
		return supplierRepository.findByStatus();
	}

	@Override
	public List<? extends org.egov.commons.utils.EntityType> filterActiveEntities(String filterKey, int maxRecords,
			Integer accountDetailTypeId) {
		return supplierRepository.findByNameLikeIgnoreCaseOrCodeLikeIgnoreCase(filterKey + "%", filterKey + "%");
	}

	@Override
	public List<? extends org.egov.commons.utils.EntityType> getAssetCodesForProjectCode(Integer accountdetailkey)
			throws ValidationException {
		return Collections.emptyList();
	}

	@Override
	public List<? extends org.egov.commons.utils.EntityType> validateEntityForRTGS(List<Long> idsList)
			throws ValidationException {
		return Collections.emptyList();
	}

	@Override
	public List<? extends org.egov.commons.utils.EntityType> getEntitiesById(List<Long> idsList)
			throws ValidationException {
		return Collections.emptyList();
	}
}
