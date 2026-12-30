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
import org.egov.egf.masters.repository.ContractorRepository;
import org.egov.enums.ContractorTypeEnum;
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
import org.egov.infra.validation.exception.ValidationException;
import org.egov.infra.workflow.entity.State;
import org.egov.infra.workflow.matrix.entity.WorkFlowMatrix;
import org.egov.infra.workflow.service.SimpleWorkflowService;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.egov.model.masters.Contractor;
import org.egov.model.masters.ContractorSearchRequest;
import org.egov.pims.commons.Position;
import org.egov.utils.FinancialConstants;
import org.hibernate.Session;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Service layer for {@link Contractor} master persistence, subledger key creation,
 * structured-to-legacy address composition, and Finance Inbox approval workflow transitions.
 *
 * <p>Supports both direct persistence ({@link #create(Contractor)}, {@link #update(Contractor)})
 * and workflow-gated operations ({@link #createWithWorkflow}, {@link #submitUpdateForApproval},
 * {@link #processWorkflowAction}) where {@code accountdetailkey} creation and live updates
 * are deferred until approval.</p>
 *
 * @author venki
 */

@Service
@Transactional(readOnly = true)
public class ContractorService implements EntityTypeService {

    @Autowired
    private ContractorRepository contractorRepository;

    @PersistenceContext
    private EntityManager entityManager;

    @Autowired
    private AccountDetailKeyService accountDetailKeyService;

    @Autowired
    private AccountdetailtypeService accountdetailtypeService;

    @Autowired(required = false)
    @Qualifier("workflowService")
    private SimpleWorkflowService<Contractor> contractorWorkflowService;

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

    public Contractor getById(final Long id) {
        return contractorRepository.findById(id).orElse(null);
    }

    @Transactional
    public Contractor create(Contractor contractor) {
        populateLegacyAddresses(contractor);
        setAuditDetails(contractor);
        contractor = contractorRepository.save(contractor);
        saveAccountDetailKey(contractor);
        return contractor;
    }

    /**
     * Composes legacy flat address columns from structured address fields when present,
     * preserving backward compatibility for downstream reports and adaptors.
     */
    public void populateLegacyAddresses(final Contractor contractor) {
        final String formattedCorr = formatStructuredAddress(
                contractor.getCorrAddressLine1(), contractor.getCorrAddressLine2(),
                contractor.getCorrCity(), contractor.getCorrState(), contractor.getCorrPincode());
        if (!formattedCorr.isEmpty()) {
            contractor.setCorrespondenceAddress(formattedCorr);
        }
        final String formattedPerm = formatStructuredAddress(
                contractor.getPermAddressLine1(), contractor.getPermAddressLine2(),
                contractor.getPermCity(), contractor.getPermState(), contractor.getPermPincode());
        if (!formattedPerm.isEmpty()) {
            contractor.setPaymentAddress(formattedPerm);
        }
    }

    private String formatStructuredAddress(final String line1, final String line2, final String city,
            final String state, final String pincode) {
        final List<String> parts = new ArrayList<>();
        if (line1 != null && !line1.trim().isEmpty()) {
            parts.add(line1.trim());
        }
        if (line2 != null && !line2.trim().isEmpty()) {
            parts.add(line2.trim());
        }
        if (city != null && !city.trim().isEmpty()) {
            parts.add(city.trim());
        }
        if (state != null && !state.trim().isEmpty()) {
            parts.add(state.trim());
        }
        if (pincode != null && !pincode.trim().isEmpty()) {
            parts.add(pincode.trim());
        }
        final String joined = String.join(", ", parts);
        return joined.length() > 250 ? joined.substring(0, 250) : joined;
    }

    @Transactional
    public void saveAccountDetailKey(Contractor contractor) {

        Accountdetailkey accountdetailkey = new Accountdetailkey();
        accountdetailkey.setDetailkey(contractor.getId().intValue());
        accountdetailkey.setDetailname(contractor.getName());
        accountdetailkey.setAccountdetailtype(accountdetailtypeService.findByName(contractor.getClass().getSimpleName()));
        accountdetailkey.setGroupid(1);
        accountDetailKeyService.create(accountdetailkey);
    }

    @Transactional
    public Contractor update(final Contractor contractor) {
        populateLegacyAddresses(contractor);
        setAuditDetails(contractor);
        return contractorRepository.save(contractor);
    }

    /**
     * Persists a new contractor in {@code PENDING_CREATE} state with status {@code Pending Approval}
     * and starts its Finance Inbox approval workflow.
     *
     * <p>Subledger key ({@code accountdetailkey}) creation is intentionally deferred until
     * an approver approves the request via {@link #processWorkflowAction}. Any caller-selected
     * initial status (other than {@code Pending Approval}) is preserved in {@code pending_payload}
     * and restored upon approval.</p>
     *
     * @param contractor new contractor entity to persist
     * @param approvalPosition HRMS position ID of the approver
     * @param approvalComent optional submission comments
     * @param workFlowAction workflow action name (typically {@code "Forward"})
     * @return saved contractor with initialized workflow state
     */
    @Transactional
    public Contractor createWithWorkflow(Contractor contractor, final Long approvalPosition,
            final String approvalComent, final String workFlowAction) {
        populateLegacyAddresses(contractor);
        setAuditDetails(contractor);
        contractor.setApprovalStatus(VendorApprovalStatus.PENDING_CREATE.name());
        final String requestedPayload = contractor.getStatus() != null
                && !"Pending Approval".equalsIgnoreCase(contractor.getStatus().getCode())
                        ? serializePendingPayload(contractor)
                        : null;
        contractor.setPendingPayload(requestedPayload);
        if (egwStatusHibDAO != null) {
            final EgwStatus pendingStatus = egwStatusHibDAO.getStatusByModuleAndCode(
                    FinancialConstants.STATUS_MODULE_NAME_CONTRACTOR, "Pending Approval");
            if (pendingStatus != null) {
                contractor.setStatus(pendingStatus);
            }
        }
        contractor = contractorRepository.save(contractor);
        transitionWorkflow(contractor, approvalPosition, approvalComent, workFlowAction);
        return contractorRepository.save(contractor);
    }

    /**
     * Stages proposed modifications for an approved contractor inside {@code pending_payload}
     * and forwards a {@code PENDING_UPDATE} workflow item to the Finance Inbox.
     *
     * <p>Refreshes the managed {@code existing} entity after serializing the payload so Hibernate
     * dirty-checking never flushes unapproved edits onto live columns before approval.</p>
     *
     * @param existing currently persisted approved contractor
     * @param updatedData proposed updated contractor fields
     * @param approvalPosition HRMS position ID of the approver
     * @param approvalComent optional submission comments
     * @param workFlowAction workflow action name (typically {@code "Forward"})
     * @return saved contractor with {@code approvalStatus = PENDING_UPDATE} and live fields untouched
     */
    @Transactional
    public Contractor submitUpdateForApproval(final Contractor existing, final Contractor updatedData,
            final Long approvalPosition, final String approvalComent, final String workFlowAction) {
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
        return contractorRepository.save(existing);
    }

    /**
     * Processes a workflow action ({@code Approve}, {@code Cancel}, {@code Reject}, or resubmission
     * {@code Forward}) on a contractor workflow item.
     *
     * <p>Validates both the allowed state transition and that the current user owns the active
     * workflow task before mutating state. On {@code Approve}: applies staged
     * {@code pending_payload} for {@code PENDING_UPDATE}, or restores the originally requested
     * status (falling back to {@code Active}) and creates the {@code accountdetailkey} for
     * {@code PENDING_CREATE}; clears {@code pending_payload}, sets {@code approvalStatus = APPROVED},
     * and ends the workflow.</p>
     *
     * @param id contractor primary key
     * @param formSubmission optional form payload (used during resubmission after rejection)
     * @param approvalPosition next owner HRMS position ID (if forwarding)
     * @param approvalComent approver/actor comments recorded in workflow state
     * @param workFlowAction workflow button action
     * @return updated contractor, or {@code null} if not found
     */
    @Transactional
    public Contractor processWorkflowAction(final Long id, final Contractor formSubmission,
            final Long approvalPosition, final String approvalComent, final String workFlowAction) {
        final Contractor contractor = getById(id);
        if (contractor == null) {
            return null;
        }
        validateWorkflowStateTransition(contractor.getApprovalStatus(), workFlowAction);
        validateCurrentUserIsOwner(contractor.getState());
        if (FinancialConstants.BUTTONAPPROVE.equalsIgnoreCase(workFlowAction)) {
            if (VendorApprovalStatus.PENDING_UPDATE.name().equals(contractor.getApprovalStatus())
                    && StringUtils.isNotBlank(contractor.getPendingPayload())) {
                applyPendingPayload(contractor, contractor.getPendingPayload());
            } else {
                if (StringUtils.isNotBlank(contractor.getPendingPayload())) {
                    final Contractor requested = deserializePendingPayload(contractor.getPendingPayload());
                    if (requested != null && requested.getStatus() != null
                            && !"Pending Approval".equalsIgnoreCase(requested.getStatus().getCode())) {
                        contractor.setStatus(requested.getStatus());
                    }
                }
                if (contractor.getStatus() == null
                        || "Pending Approval".equalsIgnoreCase(contractor.getStatus().getCode())) {
                    if (egwStatusHibDAO != null) {
                        final EgwStatus activeStatus = egwStatusHibDAO.getStatusByModuleAndCode(
                                FinancialConstants.STATUS_MODULE_NAME_CONTRACTOR, "Active");
                        if (activeStatus != null) {
                            contractor.setStatus(activeStatus);
                        }
                    }
                }
                ensureAccountDetailKey(contractor);
            }
            contractor.setPendingPayload(null);
            contractor.setApprovalStatus(VendorApprovalStatus.APPROVED.name());
            populateLegacyAddresses(contractor);
            setAuditDetails(contractor);
            transitionWorkflow(contractor, approvalPosition, approvalComent, workFlowAction);
            return contractorRepository.save(contractor);
        }

        if (FinancialConstants.BUTTONCANCEL.equalsIgnoreCase(workFlowAction)) {
            if (VendorApprovalStatus.PENDING_UPDATE.name().equals(contractor.getApprovalStatus())) {
                contractor.setPendingPayload(null);
                contractor.setApprovalStatus(VendorApprovalStatus.APPROVED.name());
            } else {
                contractor.setApprovalStatus("CANCELLED");
            }
            setAuditDetails(contractor);
            transitionWorkflow(contractor, approvalPosition, approvalComent, workFlowAction);
            return contractorRepository.save(contractor);
        }

        if (FinancialConstants.BUTTONREJECT.equalsIgnoreCase(workFlowAction)) {
            contractor.setApprovalStatus(VendorApprovalStatus.REJECTED.name());
            setAuditDetails(contractor);
            transitionWorkflow(contractor, approvalPosition, approvalComent, workFlowAction);
            return contractorRepository.save(contractor);
        }

        // Forward (resubmission after rejection)
        if (formSubmission != null) {
            if (StringUtils.isNotBlank(contractor.getPendingPayload())) {
                contractor.setPendingPayload(serializePendingPayload(formSubmission));
                contractor.setApprovalStatus(VendorApprovalStatus.PENDING_UPDATE.name());
            } else {
                applyContractorFields(contractor, formSubmission);
                contractor.setApprovalStatus(VendorApprovalStatus.PENDING_CREATE.name());
            }
        }
        setAuditDetails(contractor);
        transitionWorkflow(contractor, approvalPosition, approvalComent, workFlowAction);
        return contractorRepository.save(contractor);
    }

    private void transitionWorkflow(final Contractor contractor, final Long approvalPosition,
            final String approvalComent, final String workFlowAction) {
        if (contractorWorkflowService == null || securityUtils == null) {
            throw new ApplicationRuntimeException("Workflow service or security context is not configured.");
        }
        final User user = securityUtils.getCurrentUser();
        final String senderName = user != null ? user.getUsername() + "::" + user.getName() : "SYSTEM";
        final String natureOfTask = "Contractor Master";

        if (FinancialConstants.BUTTONREJECT.equalsIgnoreCase(workFlowAction)) {
            final Position creatorPos = getCreatorPosition(contractor.getCreatedBy());
            contractor.transition().progressWithStateCopy()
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
            contractor.transition().end()
                    .withSenderName(senderName)
                    .withComments(approvalComent)
                    .withStateValue(FinancialConstants.WORKFLOW_STATE_CANCELLED)
                    .withDateInfo(new Date())
                    .withNextAction("")
                    .withNatureOfTask(natureOfTask);
            return;
        }

        final String currState = contractor.getState() != null && contractor.getCurrentState() != null
                && !contractor.transitionCompleted() ? contractor.getCurrentState().getValue() : "";
        final WorkFlowMatrix wfmatrix = contractorWorkflowService.getWfMatrix(
                contractor.getStateType(), null, null, null, currState, null);
        final String nextState = wfmatrix != null && wfmatrix.getNextState() != null ? wfmatrix.getNextState()
                : (FinancialConstants.BUTTONAPPROVE.equalsIgnoreCase(workFlowAction) ? "END" : "Created");
        final String nextAction = wfmatrix != null && wfmatrix.getNextAction() != null ? wfmatrix.getNextAction()
                : (FinancialConstants.BUTTONAPPROVE.equalsIgnoreCase(workFlowAction) ? "END" : "Approval Pending");

        if (FinancialConstants.BUTTONAPPROVE.equalsIgnoreCase(workFlowAction)) {
            contractor.transition().end()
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

        if (contractor.getState() == null) {
            contractor.transition().start()
                    .withSenderName(senderName)
                    .withComments(approvalComent)
                    .withStateValue(nextState)
                    .withDateInfo(new Date())
                    .withOwner(ownerPos)
                    .withNextAction(nextAction)
                    .withNatureOfTask(natureOfTask)
                    .withCreatedBy(user != null ? user.getId() : ApplicationThreadLocals.getUserId())
                    .withtLastModifiedBy(user != null ? user.getId() : ApplicationThreadLocals.getUserId());
        } else if (contractor.transitionCompleted()) {
            contractor.transition().startNext()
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
            contractor.transition().progressWithStateCopy()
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

    private void ensureAccountDetailKey(final Contractor contractor) {
        if (contractor.getId() == null) {
            return;
        }
        saveAccountDetailKey(contractor);
    }

    /**
     * Serializes proposed contractor field changes to JSON for staging in {@code pending_payload}.
     *
     * @param c contractor containing proposed values
     * @return JSON string representation of mutable contractor fields
     * @throws IllegalStateException if JSON serialization fails
     */
    public String serializePendingPayload(final Contractor c) {
        try {
            final Map<String, Object> map = new LinkedHashMap<>();
            map.put("name", c.getName());
            map.put("previousName", c.getPreviousName());
            map.put("contractorType", c.getContractorType() != null ? c.getContractorType().name() : null);
            map.put("registrationNumber", c.getRegistrationNumber());
            map.put("statusId", c.getStatus() != null ? c.getStatus().getId() : null);
            map.put("msme", c.getMsme());
            map.put("urnNumber", c.getUrnNumber());
            map.put("blacklistReason", c.getBlacklistReason());
            map.put("orderReference", c.getOrderReference());
            map.put("corrAddressLine1", c.getCorrAddressLine1());
            map.put("corrAddressLine2", c.getCorrAddressLine2());
            map.put("corrCity", c.getCorrCity());
            map.put("corrState", c.getCorrState());
            map.put("corrPincode", c.getCorrPincode());
            map.put("sameAsCorrespondence", c.getSameAsCorrespondence());
            map.put("permAddressLine1", c.getPermAddressLine1());
            map.put("permAddressLine2", c.getPermAddressLine2());
            map.put("permCity", c.getPermCity());
            map.put("permState", c.getPermState());
            map.put("permPincode", c.getPermPincode());
            map.put("correspondenceAddress", c.getCorrespondenceAddress());
            map.put("paymentAddress", c.getPaymentAddress());
            map.put("contactPerson", c.getContactPerson());
            map.put("mobileNumber", c.getMobileNumber());
            map.put("email", c.getEmail());
            map.put("faxNumber", c.getFaxNumber());
            map.put("websiteUrl", c.getWebsiteUrl());
            map.put("narration", c.getNarration());
            map.put("tinNumber", c.getTinNumber());
            map.put("panNumber", c.getPanNumber());
            map.put("gstRegisteredState", c.getGstRegisteredState());
            map.put("epfNumber", c.getEpfNumber());
            map.put("esiNumber", c.getEsiNumber());
            map.put("bankId", c.getBank() != null ? c.getBank().getId() : null);
            map.put("ifscCode", c.getIfscCode());
            map.put("bankAccount", c.getBankAccount());
            return OBJECT_MAPPER.writeValueAsString(map);
        } catch (final Exception e) {
            throw new IllegalStateException("Failed to serialize pending Contractor payload", e);
        }
    }

    /**
     * Deserializes a JSON {@code pending_payload} snapshot into a detached {@link Contractor} instance
     * for Inbox preview or applying approved modifications.
     *
     * @param json staged JSON payload; may be {@code null} or blank
     * @return detached {@link Contractor} populated with staged values, or {@code null} if {@code json} is blank
     * @throws IllegalStateException if JSON deserialization fails
     */
    @SuppressWarnings("unchecked")
    public Contractor deserializePendingPayload(final String json) {
        if (StringUtils.isBlank(json)) {
            return null;
        }
        try {
            final Map<String, Object> map = OBJECT_MAPPER.readValue(json, Map.class);
            final Contractor c = new Contractor();
            c.setName((String) map.get("name"));
            c.setPreviousName((String) map.get("previousName"));
            final String typeStr = (String) map.get("contractorType");
            if (StringUtils.isNotBlank(typeStr)) {
                c.setContractorType(ContractorTypeEnum.valueOf(typeStr));
            }
            c.setRegistrationNumber((String) map.get("registrationNumber"));
            if (map.get("statusId") != null && egwStatusHibDAO != null) {
                final Integer statusId = ((Number) map.get("statusId")).intValue();
                c.setStatus(egwStatusHibDAO.findById(statusId, false));
            }
            c.setMsme((Boolean) map.get("msme"));
            c.setUrnNumber((String) map.get("urnNumber"));
            c.setBlacklistReason((String) map.get("blacklistReason"));
            c.setOrderReference((String) map.get("orderReference"));
            c.setCorrAddressLine1((String) map.get("corrAddressLine1"));
            c.setCorrAddressLine2((String) map.get("corrAddressLine2"));
            c.setCorrCity((String) map.get("corrCity"));
            c.setCorrState((String) map.get("corrState"));
            c.setCorrPincode((String) map.get("corrPincode"));
            c.setSameAsCorrespondence((Boolean) map.get("sameAsCorrespondence"));
            c.setPermAddressLine1((String) map.get("permAddressLine1"));
            c.setPermAddressLine2((String) map.get("permAddressLine2"));
            c.setPermCity((String) map.get("permCity"));
            c.setPermState((String) map.get("permState"));
            c.setPermPincode((String) map.get("permPincode"));
            c.setCorrespondenceAddress((String) map.get("correspondenceAddress"));
            c.setPaymentAddress((String) map.get("paymentAddress"));
            c.setContactPerson((String) map.get("contactPerson"));
            c.setMobileNumber((String) map.get("mobileNumber"));
            c.setEmail((String) map.get("email"));
            c.setFaxNumber((String) map.get("faxNumber"));
            c.setWebsiteUrl((String) map.get("websiteUrl"));
            c.setNarration((String) map.get("narration"));
            c.setTinNumber((String) map.get("tinNumber"));
            c.setPanNumber((String) map.get("panNumber"));
            c.setGstRegisteredState((String) map.get("gstRegisteredState"));
            c.setEpfNumber((String) map.get("epfNumber"));
            c.setEsiNumber((String) map.get("esiNumber"));
            if (map.get("bankId") != null && createBankService != null) {
                final Integer bankId = ((Number) map.get("bankId")).intValue();
                final Bank bank = createBankService.getById(bankId);
                c.setBank(bank);
            }
            c.setIfscCode((String) map.get("ifscCode"));
            c.setBankAccount((String) map.get("bankAccount"));
            return c;
        } catch (final Exception e) {
            throw new IllegalStateException("Failed to deserialize pending Contractor payload", e);
        }
    }

    private void applyPendingPayload(final Contractor target, final String json) {
        final Contractor staged = deserializePendingPayload(json);
        if (staged != null) {
            applyContractorFields(target, staged);
        }
    }

    private void applyContractorFields(final Contractor target, final Contractor src) {
        target.setName(src.getName());
        target.setPreviousName(src.getPreviousName());
        target.setContractorType(src.getContractorType());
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

    private void setAuditDetails(Contractor contractor) {
        if (contractor.getId() == null) {
            contractor.setCreatedDate(new Date());
            contractor.setCreatedBy(ApplicationThreadLocals.getUserId());
        }
        contractor.setLastModifiedDate(new Date());
        contractor.setLastModifiedBy(ApplicationThreadLocals.getUserId());
    }

    public List<Contractor> search(final ContractorSearchRequest contractorSearchRequest) {
        final CriteriaBuilder cb = entityManager.getCriteriaBuilder();
        final CriteriaQuery<Contractor> createQuery = cb.createQuery(Contractor.class);
        final Root<Contractor> contractors = createQuery.from(Contractor.class);
        createQuery.select(contractors);
        final Metamodel m = entityManager.getMetamodel();
        final EntityType<Contractor> contractorEntityType = m.entity(Contractor.class);

        final List<Predicate> predicates = new ArrayList<>();
        if (contractorSearchRequest.getName() != null) {
            final String name = "%" + contractorSearchRequest.getName().toLowerCase() + "%";
            predicates.add(cb.isNotNull(contractors.get("name")));
            predicates.add(cb.like(
                    cb.lower(contractors.get(contractorEntityType.getDeclaredSingularAttribute("name", String.class))), name));
        }
        if (contractorSearchRequest.getCode() != null) {
            final String code = "%" + contractorSearchRequest.getCode().toLowerCase() + "%";
            predicates.add(cb.isNotNull(contractors.get("code")));
            predicates.add(cb.like(
                    cb.lower(contractors.get(contractorEntityType.getDeclaredSingularAttribute("code", String.class))), code));
        }

        createQuery.where(predicates.toArray(new Predicate[] {}));
        final TypedQuery<Contractor> query = entityManager.createQuery(createQuery);
        return query.getResultList();

    }

    public List<Contractor> getAllActiveContractors() {
        return contractorRepository.findByStatus();
    }
    
    @Override
    public List<? extends org.egov.commons.utils.EntityType> getAllActiveEntities(Integer accountDetailTypeId) {
        return contractorRepository.findByStatus();
    }

    @Override
    public List<? extends org.egov.commons.utils.EntityType> filterActiveEntities(String filterKey, int maxRecords,
            Integer accountDetailTypeId) {
        return contractorRepository.findByNameLikeIgnoreCaseOrCodeLikeIgnoreCase(filterKey + "%", filterKey + "%");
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
