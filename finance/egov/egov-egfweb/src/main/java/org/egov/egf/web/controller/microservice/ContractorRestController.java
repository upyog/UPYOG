package org.egov.egf.web.controller.microservice;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;

import org.apache.commons.lang3.StringUtils;
import org.egov.commons.Bank;
import org.egov.commons.EgwStatus;
import org.egov.commons.dao.EgwStatusHibernateDAO;
import org.egov.egf.commons.bank.service.CreateBankService;
import org.egov.egf.masters.repository.ContractorRepository;
import org.egov.egf.masters.services.ContractorService;
import org.egov.egf.masters.services.RequesterServicedxVerification;
import org.egov.egf.masters.services.RequesterServicedxVerification.GstVerificationResult;
import org.egov.egf.masters.services.RequesterServicedxVerification.IfscLookupResult;
import org.egov.egf.masters.services.RequesterServicedxVerification.PanVerificationResult;
import org.egov.egf.web.controller.microservice.entity.ContractorAddressContract;
import org.egov.egf.web.controller.microservice.entity.ContractorAuditDetails;
import org.egov.egf.web.controller.microservice.entity.ContractorContract;
import org.egov.egf.web.controller.microservice.entity.ContractorRestRequest;
import org.egov.egf.web.controller.microservice.entity.ContractorRestResponse;
import org.egov.egf.web.controller.microservice.entity.ContractorRestSearchCriteria;
import org.egov.egf.web.controller.microservice.entity.ContractorRestSearchRequest;
import org.egov.enums.ContractorTypeEnum;
import org.egov.enums.VendorApprovalStatus;
import org.egov.enums.VendorCreatedSource;
import org.egov.infra.config.core.ApplicationThreadLocals;
import org.egov.infra.exception.ApplicationRuntimeException;
import org.egov.infra.microservice.models.RequestInfo;
import org.egov.infra.microservice.models.ResponseInfo;
import org.egov.infra.microservice.models.UserInfo;
import org.egov.infra.microservice.utils.MicroserviceUtils;
import org.egov.infra.validation.exception.ValidationError;
import org.egov.infra.validation.exception.ValidationException;
import org.egov.infra.validation.regex.Constants;
import org.egov.model.masters.Contractor;
import org.egov.utils.FinancialConstants;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST integration controller for Works Management Contractor operations ({@code /rest/contractor}).
 *
 * <p>Reuses {@link ContractorService}, {@link ContractorRepository}, and the {@code egf_contractor} table.
 * Both {@code _create} and {@code _update} route through the Finance Inbox approval workflow
 * ({@code PENDING_CREATE} / {@code PENDING_UPDATE}); {@code _update} rejects modifications while
 * an approval is already pending. Responses expose {@code approvalStatus}, {@code approvalPending},
 * {@code approvalComments}, and {@code approvalActionDate} so Works can track status.</p>
 */
@RestController
@RequestMapping("/rest/contractor")
public class ContractorRestController {

	private static final String VENDOR_TYPE_CONTRACTOR = "CONTRACTOR";

	@Autowired
	private ContractorService contractorService;

	@Autowired
	private ContractorRepository contractorRepository;

	@Autowired
	private CreateBankService createBankService;

	@Autowired
	private EgwStatusHibernateDAO egwStatusHibDAO;

	@Autowired
	private RequesterServicedxVerification requesterServicedxVerification;

	@PersistenceContext
	private EntityManager entityManager;

	/**
	 * Submits a new Contractor creation request into the Finance Inbox approval workflow
	 * ({@code approvalStatus = PENDING_CREATE}, {@code status = Pending Approval}).
	 *
	 * <p>Only {@code "Forward"} (or blank, defaulting to {@code "Forward"}) is accepted for
	 * {@code workFlowAction}; any other value fails with {@code INVALID_WORKFLOW_ACTION}.</p>
	 *
	 * @param request REST request containing {@code RequestInfo}, contractor payload, and approver position
	 * @param queryTenantId optional {@code tenantId} query parameter (falls back to request/contractor tenant)
	 * @return {@link ContractorRestResponse} containing the created pending contractor
	 * @throws ValidationException if mandatory fields, formats, uniqueness checks, or workflow action fail
	 */
	@PostMapping(value = "/_create")
	public ContractorRestResponse create(@RequestBody final ContractorRestRequest request,
			@RequestParam(value = "tenantId", required = false) final String queryTenantId) {
		final ContractorContract contract = request != null ? request.getContractor() : null;
		final String tenantId = resolveTenantId(queryTenantId, request != null ? request.getTenantId() : null,
				contract != null ? contract.getTenantId() : null);
		setContext(tenantId, request != null ? request.getRequestInfo() : null);

		final List<ValidationError> errors = new ArrayList<>();
		if (contract == null) {
			errors.add(new ValidationError("CONTRACTOR_MANDATORY_FIELD_MISSING", "contractor object is mandatory"));
			throw new ValidationException(errors);
		}
		validateVendorType(contract.getVendorType(), errors);

		final Contractor entity = new Contractor();
		entity.setCreatedSource(VendorCreatedSource.WORKS.name());
		applyContractToEntity(contract, entity, false, errors);
		final UserInfo callerUserInfo = request.getRequestInfo() != null
				? request.getRequestInfo().getUserInfo() : null;
		validateForCreate(entity, callerUserInfo, errors);
		if (!errors.isEmpty()) {
			throw new ValidationException(errors);
		}

		final String action = resolveForwardAction(request.getWorkFlowAction());
		final Contractor saved = contractorService.createWithWorkflow(
				entity, request.getApprovalPosition(), request.getApprovalComent(), action);
		return buildSuccessResponse(request.getRequestInfo(),
				Collections.singletonList(toContract(saved, tenantId)), 1);
	}

	/**
	 * Searches contractors using optional filters including a single {@code approvalStatus}
	 * ({@code PENDING}, {@code APPROVED}, or {@code REJECTED}).
	 *
	 * <p>When both {@code approvalStatus} is omitted and {@code includePending} is {@code false},
	 * approved, legacy {@code NULL}, and {@code PENDING_UPDATE} records are returned so approved
	 * contractors with staged edits remain visible. {@code totalCount} reflects all matching rows
	 * across pages, and an invalid {@code entityType} fails with {@code CONTRACTOR_INVALID_FORMAT}.</p>
	 *
	 * @param request REST search request containing {@code RequestInfo} and {@code searchCriteria}
	 * @param queryTenantId optional {@code tenantId} query parameter
	 * @return {@link ContractorRestResponse} containing matching contractors and {@code totalCount}
	 */
	@PostMapping(value = "/_search")
	public ContractorRestResponse search(@RequestBody final ContractorRestSearchRequest request,
			@RequestParam(value = "tenantId", required = false) final String queryTenantId) {
		final ContractorRestSearchCriteria criteria = request != null && request.getSearchCriteria() != null
				? request.getSearchCriteria()
				: new ContractorRestSearchCriteria();
		final String tenantId = resolveTenantId(queryTenantId, request != null ? request.getTenantId() : null,
				criteria.getTenantId());
		setContext(tenantId, request != null ? request.getRequestInfo() : null);

		if (StringUtils.isNotBlank(criteria.getVendorType())
				&& !VENDOR_TYPE_CONTRACTOR.equalsIgnoreCase(criteria.getVendorType().trim())) {
			throw new ValidationException(Collections.singletonList(
					new ValidationError("CONTRACTOR_INVALID_VENDOR_TYPE", "vendorType must be CONTRACTOR")));
		}

		final CriteriaBuilder cb = entityManager.getCriteriaBuilder();
		final CriteriaQuery<Contractor> cq = cb.createQuery(Contractor.class);
		final Root<Contractor> root = cq.from(Contractor.class);
		cq.select(root);

		final List<Predicate> predicates = buildSearchPredicates(cb, root, criteria);

		cq.where(predicates.toArray(new Predicate[0]));
		cq.orderBy(cb.asc(root.get("id")));

		final TypedQuery<Contractor> query = entityManager.createQuery(cq);
		final int offset = criteria.getOffset() != null && criteria.getOffset() >= 0 ? criteria.getOffset() : 0;
		final int limit = criteria.getLimit() != null && criteria.getLimit() > 0 ? Math.min(criteria.getLimit(), 200) : 50;
		query.setFirstResult(offset);
		query.setMaxResults(limit);

		final List<Contractor> results = query.getResultList();

		final CriteriaQuery<Long> countCq = cb.createQuery(Long.class);
		final Root<Contractor> countRoot = countCq.from(Contractor.class);
		countCq.select(cb.count(countRoot));
		countCq.where(buildSearchPredicates(cb, countRoot, criteria).toArray(new Predicate[0]));
		final long totalCount = entityManager.createQuery(countCq).getSingleResult();

		final List<ContractorContract> contracts = new ArrayList<>(results.size());
		for (final Contractor c : results) {
			contracts.add(toContract(c, tenantId));
		}
		return buildSuccessResponse(request != null ? request.getRequestInfo() : null, contracts, (int) totalCount);
	}

	private List<Predicate> buildSearchPredicates(final CriteriaBuilder cb, final Root<Contractor> root,
			final ContractorRestSearchCriteria criteria) {
		final List<Predicate> predicates = new ArrayList<>();
		if (StringUtils.isNotBlank(criteria.getCode())) {
			predicates.add(cb.equal(cb.lower(root.get("code")), criteria.getCode().trim().toLowerCase()));
		}
		if (StringUtils.isNotBlank(criteria.getName())) {
			predicates.add(cb.like(cb.lower(root.get("name")), "%" + criteria.getName().trim().toLowerCase() + "%"));
		}
		if (StringUtils.isNotBlank(criteria.getStatus())) {
			predicates.add(cb.equal(cb.lower(root.get("status").get("code")), criteria.getStatus().trim().toLowerCase()));
		}
		if (StringUtils.isNotBlank(criteria.getEntityType())) {
			final ContractorTypeEnum typeEnum = parseEntityType(criteria.getEntityType());
			if (typeEnum == null) {
				throw new ValidationException(Collections.singletonList(
						new ValidationError("CONTRACTOR_INVALID_FORMAT",
								"Invalid entityType: " + criteria.getEntityType())));
			}
			predicates.add(cb.equal(root.get("contractorType"), typeEnum));
		}
		if (StringUtils.isNotBlank(criteria.getGstin())) {
			predicates.add(cb.equal(cb.lower(root.get("tinNumber")), criteria.getGstin().trim().toLowerCase()));
		}
		if (StringUtils.isNotBlank(criteria.getPanNumber())) {
			predicates.add(cb.equal(cb.lower(root.get("panNumber")), criteria.getPanNumber().trim().toLowerCase()));
		}
		if (StringUtils.isNotBlank(criteria.getMobileNumber())) {
			predicates.add(cb.equal(root.get("mobileNumber"), criteria.getMobileNumber().trim()));
		}
		if (criteria.getLastModifiedSince() != null) {
			predicates.add(cb.greaterThanOrEqualTo(root.get("lastModifiedDate"), new Date(criteria.getLastModifiedSince())));
		}
		if (StringUtils.isNotBlank(criteria.getApprovalStatus())) {
			final String st = criteria.getApprovalStatus().trim().toUpperCase();
			if ("PENDING".equals(st)) {
				predicates.add(cb.upper(root.get("approvalStatus")).in(
						VendorApprovalStatus.PENDING_CREATE.name(), VendorApprovalStatus.PENDING_UPDATE.name()));
			} else if (VendorApprovalStatus.APPROVED.name().equals(st)) {
				predicates.add(cb.or(
						cb.isNull(root.get("approvalStatus")),
						cb.equal(cb.upper(root.get("approvalStatus")), VendorApprovalStatus.APPROVED.name())));
			} else {
				predicates.add(cb.equal(cb.upper(root.get("approvalStatus")), st));
			}
		} else if (!Boolean.TRUE.equals(criteria.getIncludePending())) {
			predicates.add(cb.or(
					cb.isNull(root.get("approvalStatus")),
					cb.equal(root.get("approvalStatus"), VendorApprovalStatus.APPROVED.name()),
					cb.equal(root.get("approvalStatus"), VendorApprovalStatus.PENDING_UPDATE.name())));
		}
		return predicates;
	}

	/**
	 * Stages proposed modifications to an approved Contractor inside {@code pending_payload} and
	 * forwards a {@code PENDING_UPDATE} task to the Finance Inbox.
	 *
	 * <p>Rejects updates while the contractor is already in {@code PENDING_CREATE} or {@code PENDING_UPDATE}
	 * ({@code CONTRACTOR_PENDING_APPROVAL}), and automatically records {@code previousName} when
	 * {@code name} changes.</p>
	 *
	 * @param request REST update request containing {@code RequestInfo}, contractor changes, and approver position
	 * @param queryTenantId optional {@code tenantId} query parameter
	 * @return {@link ContractorRestResponse} with the untouched live record and {@code approvalStatus = PENDING_UPDATE}
	 * @throws ValidationException if contractor is not found, pending approval, or validation fails
	 */
	@PostMapping(value = "/_update")
	public ContractorRestResponse update(@RequestBody final ContractorRestRequest request,
			@RequestParam(value = "tenantId", required = false) final String queryTenantId) {
		final ContractorContract contract = request != null ? request.getContractor() : null;
		final String tenantId = resolveTenantId(queryTenantId, request != null ? request.getTenantId() : null,
				contract != null ? contract.getTenantId() : null);
		setContext(tenantId, request != null ? request.getRequestInfo() : null);

		final List<ValidationError> errors = new ArrayList<>();
		if (contract == null) {
			errors.add(new ValidationError("CONTRACTOR_MANDATORY_FIELD_MISSING", "contractor object is mandatory"));
			throw new ValidationException(errors);
		}
		validateVendorType(contract.getVendorType(), errors);

		Contractor existing = null;
		if (StringUtils.isNotBlank(contract.getCode())) {
			existing = contractorRepository.findByCodeIgnoreCase(contract.getCode().trim());
		} else if (contract.getId() != null) {
			existing = contractorService.getById(contract.getId());
		} else {
			errors.add(new ValidationError("CONTRACTOR_MANDATORY_FIELD_MISSING", "code is mandatory for update"));
		}
		if (!errors.isEmpty()) {
			throw new ValidationException(errors);
		}
		if (existing == null) {
			throw new ValidationException(Collections.singletonList(
					new ValidationError("CONTRACTOR_NOT_FOUND", "Contractor not found for code: " + contract.getCode())));
		}
		if (VendorApprovalStatus.isPending(existing.getApprovalStatus())) {
			throw new ValidationException(Collections.singletonList(
					new ValidationError("CONTRACTOR_PENDING_APPROVAL",
							"Contractor is currently Pending Approval and cannot be modified until approved.")));
		}

		final boolean isLegacy = isLegacyContractor(existing);
		final Contractor staged = new Contractor();
		staged.setId(existing.getId());
		staged.setCode(existing.getCode());
		staged.setName(existing.getName());
		staged.setPreviousName(existing.getPreviousName());
		staged.setContractorType(existing.getContractorType());
		staged.setRegistrationNumber(existing.getRegistrationNumber());
		staged.setStatus(existing.getStatus());
		staged.setMsme(existing.getMsme());
		staged.setUrnNumber(existing.getUrnNumber());
		staged.setBlacklistReason(existing.getBlacklistReason());
		staged.setOrderReference(existing.getOrderReference());
		staged.setCorrAddressLine1(existing.getCorrAddressLine1());
		staged.setCorrAddressLine2(existing.getCorrAddressLine2());
		staged.setCorrCity(existing.getCorrCity());
		staged.setCorrState(existing.getCorrState());
		staged.setCorrPincode(existing.getCorrPincode());
		staged.setSameAsCorrespondence(existing.getSameAsCorrespondence());
		staged.setPermAddressLine1(existing.getPermAddressLine1());
		staged.setPermAddressLine2(existing.getPermAddressLine2());
		staged.setPermCity(existing.getPermCity());
		staged.setPermState(existing.getPermState());
		staged.setPermPincode(existing.getPermPincode());
		staged.setCorrespondenceAddress(existing.getCorrespondenceAddress());
		staged.setPaymentAddress(existing.getPaymentAddress());
		staged.setContactPerson(existing.getContactPerson());
		staged.setMobileNumber(existing.getMobileNumber());
		staged.setEmail(existing.getEmail());
		staged.setFaxNumber(existing.getFaxNumber());
		staged.setWebsiteUrl(existing.getWebsiteUrl());
		staged.setNarration(existing.getNarration());
		staged.setTinNumber(existing.getTinNumber());
		staged.setPanNumber(existing.getPanNumber());
		staged.setGstRegisteredState(existing.getGstRegisteredState());
		staged.setEpfNumber(existing.getEpfNumber());
		staged.setEsiNumber(existing.getEsiNumber());
		staged.setBank(existing.getBank());
		staged.setIfscCode(existing.getIfscCode());
		staged.setBankAccount(existing.getBankAccount());

		applyContractToEntity(contract, staged, isLegacy, errors);
		if (StringUtils.isNotBlank(existing.getName()) && StringUtils.isNotBlank(staged.getName())
				&& !existing.getName().trim().equals(staged.getName().trim())) {
			staged.setPreviousName(existing.getName());
		}
		final UserInfo callerUserInfo = request.getRequestInfo() != null
				? request.getRequestInfo().getUserInfo() : null;
		validateForUpdate(staged, isLegacy, callerUserInfo, errors);
		if (!errors.isEmpty()) {
			throw new ValidationException(errors);
		}

		final String action = resolveForwardAction(request.getWorkFlowAction());
		final Contractor saved = contractorService.submitUpdateForApproval(
				existing, staged, request.getApprovalPosition(), request.getApprovalComent(), action);
		return buildSuccessResponse(request.getRequestInfo(),
				Collections.singletonList(toContract(saved, tenantId)), 1);
	}

	private void applyContractToEntity(final ContractorContract c, final Contractor entity, final boolean isLegacy,
			final List<ValidationError> errors) {
		if (entity.getId() == null && StringUtils.isNotBlank(c.getCode())) {
			entity.setCode(c.getCode().trim());
		}
		if (c.getName() != null) {
			entity.setName(c.getName().trim());
		}
		if (StringUtils.isNotBlank(c.getEntityType())) {
			final ContractorTypeEnum typeEnum = parseEntityType(c.getEntityType());
			if (typeEnum == null) {
				errors.add(new ValidationError("CONTRACTOR_INVALID_FORMAT",
						"entityType must be one of FIRM, INDIVIDUALS, COMPANY, LLP"));
			} else {
				entity.setContractorType(typeEnum);
			}
		}
		if (c.getRegistrationNumber() != null) {
			entity.setRegistrationNumber(StringUtils.trimToNull(c.getRegistrationNumber().toUpperCase()));
		}
		if (c.getMsme() != null) {
			entity.setMsme(c.getMsme());
		}
		if (!Boolean.TRUE.equals(entity.getMsme())) {
			entity.setUrnNumber(null);
		} else if (c.getUrnNumber() != null) {
			entity.setUrnNumber(StringUtils.trimToNull(c.getUrnNumber().toUpperCase()));
		}
		if (StringUtils.isNotBlank(c.getStatus())) {
			final EgwStatus status = egwStatusHibDAO.getStatusByModuleAndCode(
					FinancialConstants.STATUS_MODULE_NAME_CONTRACTOR, c.getStatus().trim());
			if (status == null) {
				errors.add(new ValidationError("CONTRACTOR_INVALID_MASTER_REF",
						"Invalid contractor status: " + c.getStatus()));
			} else {
				entity.setStatus(status);
			}
		}
		if (c.getBlacklistReason() != null) {
			entity.setBlacklistReason(StringUtils.trimToNull(c.getBlacklistReason()));
		}
		if (c.getOrderReference() != null) {
			entity.setOrderReference(StringUtils.trimToNull(c.getOrderReference()));
		}
		if (entity.getStatus() != null && !isBlacklistedOrDebarred(entity.getStatus())) {
			entity.setBlacklistReason(null);
			entity.setOrderReference(null);
		}

		if (c.getSameAsCorrespondence() != null) {
			entity.setSameAsCorrespondence(c.getSameAsCorrespondence());
		}
		if (c.getCorrespondenceAddress() != null) {
			final ContractorAddressContract corr = c.getCorrespondenceAddress();
			entity.setCorrAddressLine1(StringUtils.trimToNull(corr.getAddressLine1()));
			entity.setCorrAddressLine2(StringUtils.trimToNull(corr.getAddressLine2()));
			entity.setCorrCity(StringUtils.trimToNull(corr.getCity()));
			entity.setCorrState(StringUtils.trimToNull(corr.getState()) != null ? corr.getState().trim().toUpperCase() : null);
			entity.setCorrPincode(StringUtils.trimToNull(corr.getPincode()));
		}
		if (Boolean.TRUE.equals(entity.getSameAsCorrespondence()) && entity.getCorrAddressLine1() != null) {
			entity.setPermAddressLine1(entity.getCorrAddressLine1());
			entity.setPermAddressLine2(entity.getCorrAddressLine2());
			entity.setPermCity(entity.getCorrCity());
			entity.setPermState(entity.getCorrState());
			entity.setPermPincode(entity.getCorrPincode());
		} else if (c.getPermanentAddress() != null) {
			final ContractorAddressContract perm = c.getPermanentAddress();
			entity.setPermAddressLine1(StringUtils.trimToNull(perm.getAddressLine1()));
			entity.setPermAddressLine2(StringUtils.trimToNull(perm.getAddressLine2()));
			entity.setPermCity(StringUtils.trimToNull(perm.getCity()));
			entity.setPermState(StringUtils.trimToNull(perm.getState()) != null ? perm.getState().trim().toUpperCase() : null);
			entity.setPermPincode(StringUtils.trimToNull(perm.getPincode()));
		}
		if (isLegacy && c.getCorrespondenceAddress() == null && StringUtils.isNotBlank(c.getLegacyCorrespondenceAddress())) {
			entity.setCorrespondenceAddress(c.getLegacyCorrespondenceAddress().trim());
		}
		if (isLegacy && c.getPermanentAddress() == null && c.getLegacyPermanentAddress() != null) {
			entity.setPaymentAddress(StringUtils.trimToNull(c.getLegacyPermanentAddress()));
		}
		contractorService.populateLegacyAddresses(entity);

		if (c.getContactPerson() != null) {
			entity.setContactPerson(c.getContactPerson().trim());
		}
		if (c.getMobileNumber() != null) {
			entity.setMobileNumber(c.getMobileNumber().trim());
		}
		if (c.getEmail() != null) {
			entity.setEmail(StringUtils.trimToNull(c.getEmail()));
		}
		if (c.getFaxNumber() != null) {
			entity.setFaxNumber(StringUtils.trimToNull(c.getFaxNumber()));
		}
		if (c.getWebsiteUrl() != null) {
			entity.setWebsiteUrl(StringUtils.trimToNull(c.getWebsiteUrl()));
		}
		if (c.getNarration() != null) {
			entity.setNarration(StringUtils.trimToNull(c.getNarration()));
		}

		if (StringUtils.isNotBlank(c.getGstin())) {
			final String gst = c.getGstin().trim().toUpperCase();
			entity.setTinNumber(gst);
			if (StringUtils.isBlank(c.getPanNumber()) && gst.length() >= 12) {
				entity.setPanNumber(gst.substring(2, 12));
			}
		}
		if (StringUtils.isNotBlank(c.getPanNumber())) {
			entity.setPanNumber(c.getPanNumber().trim().toUpperCase());
		}
		if (StringUtils.isNotBlank(c.getGstRegisteredState())) {
			entity.setGstRegisteredState(c.getGstRegisteredState().trim().toUpperCase());
		}
		if (c.getEpfNumber() != null) {
			entity.setEpfNumber(StringUtils.trimToNull(c.getEpfNumber()));
		}
		if (c.getEsiNumber() != null) {
			entity.setEsiNumber(StringUtils.trimToNull(c.getEsiNumber()));
		}
		if (c.getBankId() != null || StringUtils.isNotBlank(c.getBankCode()) || StringUtils.isNotBlank(c.getBankName())) {
			final Bank bank = resolveBank(c.getBankId(), c.getBankCode(), c.getBankName());
			if (bank == null) {
				errors.add(new ValidationError("CONTRACTOR_INVALID_MASTER_REF", "Invalid bank reference"));
			} else {
				entity.setBank(bank);
			}
		}
		if (c.getIfscCode() != null) {
			entity.setIfscCode(StringUtils.trimToNull(c.getIfscCode().toUpperCase()));
		}
		if (c.getBankAccount() != null) {
			entity.setBankAccount(StringUtils.trimToNull(c.getBankAccount()));
		}
	}

	private void validateForCreate(final Contractor entity, final UserInfo callerUserInfo,
			final List<ValidationError> errors) {
		if (StringUtils.isBlank(entity.getCode())) {
			errors.add(new ValidationError("CONTRACTOR_MANDATORY_FIELD_MISSING", "code is mandatory"));
		} else if (contractorRepository.existsByCodeIgnoreCase(entity.getCode())) {
			errors.add(new ValidationError("CONTRACTOR_DUPLICATE_CODE",
					"Contractor with code " + entity.getCode() + " already exists"));
		}
		if (StringUtils.isBlank(entity.getName())) {
			errors.add(new ValidationError("CONTRACTOR_MANDATORY_FIELD_MISSING", "name is mandatory"));
		}
		if (entity.getStatus() == null) {
			errors.add(new ValidationError("CONTRACTOR_MANDATORY_FIELD_MISSING", "status is mandatory"));
		} else if (isBlacklistedOrDebarred(entity.getStatus())) {
			if (StringUtils.isBlank(entity.getBlacklistReason())) {
				errors.add(new ValidationError("CONTRACTOR_MANDATORY_FIELD_MISSING",
						"blacklistReason is mandatory when status is Blacklisted/Debarred"));
			}
			if (StringUtils.isBlank(entity.getOrderReference())) {
				errors.add(new ValidationError("CONTRACTOR_MANDATORY_FIELD_MISSING",
						"orderReference is mandatory when status is Blacklisted/Debarred"));
			}
		}
		if (Boolean.TRUE.equals(entity.getMsme()) && StringUtils.isBlank(entity.getUrnNumber())) {
			errors.add(new ValidationError("CONTRACTOR_MANDATORY_FIELD_MISSING", "urnNumber is mandatory when msme is true"));
		}
		validateEntityTypeRules(entity, errors);
		validateStructuredAddress(entity.getCorrAddressLine1(), entity.getCorrCity(), entity.getCorrState(),
				entity.getCorrPincode(), "correspondenceAddress", errors);
		validateStructuredAddress(entity.getPermAddressLine1(), entity.getPermCity(), entity.getPermState(),
				entity.getPermPincode(), "permanentAddress", errors);
		validateCommonContactAndBank(entity, false, callerUserInfo, errors);

		if (StringUtils.isBlank(entity.getTinNumber())) {
			errors.add(new ValidationError("CONTRACTOR_MANDATORY_FIELD_MISSING", "gstin is mandatory"));
		} else if (entity.getTinNumber().length() != 15 || !entity.getTinNumber().matches(Constants.ALPHANUMERIC)) {
			errors.add(new ValidationError("CONTRACTOR_INVALID_FORMAT", "gstin must be 15 alphanumeric characters"));
		} else if (entity.getId() == null ? contractorRepository.existsByTinNumberIgnoreCase(entity.getTinNumber())
				: contractorRepository.existsByTinNumberIgnoreCaseAndIdNot(entity.getTinNumber(), entity.getId())) {
			errors.add(new ValidationError("CONTRACTOR_DUPLICATE_GSTIN",
					"Contractor with GSTIN " + entity.getTinNumber() + " already exists"));
		} else {
			final GstVerificationResult gstResult = requesterServicedxVerification.verifyGstin(entity.getTinNumber(), null, callerUserInfo);
			if (gstResult.isServiceAvailable()) {
				if (!gstResult.isVerified()) {
					errors.add(new ValidationError("CONTRACTOR_INVALID_GSTIN",
							StringUtils.defaultIfBlank(gstResult.getErrorMessage(), "GSTIN verification failed")));
				} else {
					if (StringUtils.isNotBlank(gstResult.getState())) {
						entity.setGstRegisteredState(gstResult.getState());
					}
					if (StringUtils.isBlank(entity.getPanNumber()) && StringUtils.isNotBlank(gstResult.getPan())) {
						entity.setPanNumber(gstResult.getPan());
					}
				}
			}
		}

		if (StringUtils.isBlank(entity.getPanNumber())) {
			errors.add(new ValidationError("CONTRACTOR_MANDATORY_FIELD_MISSING", "panNumber is mandatory"));
		} else if (!entity.getPanNumber().matches(Constants.PANNUMBER)) {
			errors.add(new ValidationError("CONTRACTOR_INVALID_FORMAT", "panNumber must match XXXXX1234X"));
		} else if (StringUtils.isNotBlank(entity.getTinNumber()) && entity.getTinNumber().length() == 15
				&& !entity.getPanNumber().equals(entity.getTinNumber().substring(2, 12))) {
			errors.add(new ValidationError("CONTRACTOR_GST_PAN_MISMATCH",
					"panNumber must match characters 3-12 of gstin"));
		} else {
			final PanVerificationResult panResult = requesterServicedxVerification.verifyPan(
					entity.getPanNumber(), null, null, callerUserInfo);
			if (panResult.isServiceAvailable() && !panResult.isVerified()) {
				errors.add(new ValidationError("CONTRACTOR_INVALID_PAN",
						StringUtils.defaultIfBlank(panResult.getErrorMessage(), "PAN verification failed")));
			}
		}

		if (StringUtils.isBlank(entity.getGstRegisteredState())) {
			errors.add(new ValidationError("CONTRACTOR_MANDATORY_FIELD_MISSING", "gstRegisteredState is mandatory"));
		}
	}

	private void validateForUpdate(final Contractor entity, final boolean isLegacy, final UserInfo callerUserInfo,
			final List<ValidationError> errors) {
		if (Boolean.TRUE.equals(entity.getMsme()) && StringUtils.isBlank(entity.getUrnNumber())) {
			errors.add(new ValidationError("CONTRACTOR_MANDATORY_FIELD_MISSING", "urnNumber is mandatory when msme is true"));
		}
		if (isBlacklistedOrDebarred(entity.getStatus())) {
			if (StringUtils.isBlank(entity.getBlacklistReason())) {
				errors.add(new ValidationError("CONTRACTOR_MANDATORY_FIELD_MISSING",
						"blacklistReason is mandatory when status is Blacklisted/Debarred"));
			}
			if (StringUtils.isBlank(entity.getOrderReference())) {
				errors.add(new ValidationError("CONTRACTOR_MANDATORY_FIELD_MISSING",
						"orderReference is mandatory when status is Blacklisted/Debarred"));
			}
		}
		if (!isLegacy) {
			if (StringUtils.isBlank(entity.getName())) {
				errors.add(new ValidationError("CONTRACTOR_MANDATORY_FIELD_MISSING", "name is mandatory"));
			}
			if (entity.getStatus() == null) {
				errors.add(new ValidationError("CONTRACTOR_MANDATORY_FIELD_MISSING", "status is mandatory"));
			}
			validateEntityTypeRules(entity, errors);
			validateStructuredAddress(entity.getCorrAddressLine1(), entity.getCorrCity(), entity.getCorrState(),
					entity.getCorrPincode(), "correspondenceAddress", errors);
			validateStructuredAddress(entity.getPermAddressLine1(), entity.getPermCity(), entity.getPermState(),
					entity.getPermPincode(), "permanentAddress", errors);
			validateCommonContactAndBank(entity, false, callerUserInfo, errors);
			validateGstAndPan(entity, callerUserInfo, errors);
			return;
		}
		if (StringUtils.isBlank(entity.getName())) {
			errors.add(new ValidationError("CONTRACTOR_MANDATORY_FIELD_MISSING", "name is mandatory"));
		}
		if (StringUtils.isBlank(entity.getCorrespondenceAddress())) {
			errors.add(new ValidationError("CONTRACTOR_MANDATORY_FIELD_MISSING", "correspondenceAddress is mandatory"));
		}
		if (entity.getStatus() == null) {
			errors.add(new ValidationError("CONTRACTOR_MANDATORY_FIELD_MISSING", "status is mandatory"));
		}
		if (StringUtils.isNotBlank(entity.getTinNumber()) && !"NIL".equalsIgnoreCase(entity.getTinNumber())
				&& contractorRepository.existsByTinNumberIgnoreCaseAndIdNot(entity.getTinNumber(), entity.getId())) {
			errors.add(new ValidationError("CONTRACTOR_DUPLICATE_GSTIN",
					"Contractor with GSTIN " + entity.getTinNumber() + " already exists"));
		}
		validateCommonContactAndBank(entity, true, callerUserInfo, errors);
	}

	private void validateGstAndPan(final Contractor entity, final UserInfo callerUserInfo,
			final List<ValidationError> errors) {
		if (StringUtils.isBlank(entity.getTinNumber())) {
			errors.add(new ValidationError("CONTRACTOR_MANDATORY_FIELD_MISSING", "gstin is mandatory"));
		} else if (entity.getTinNumber().length() != 15 || !entity.getTinNumber().matches(Constants.ALPHANUMERIC)) {
			errors.add(new ValidationError("CONTRACTOR_INVALID_FORMAT", "gstin must be 15 alphanumeric characters"));
		} else if (entity.getId() == null ? contractorRepository.existsByTinNumberIgnoreCase(entity.getTinNumber())
				: contractorRepository.existsByTinNumberIgnoreCaseAndIdNot(entity.getTinNumber(), entity.getId())) {
			errors.add(new ValidationError("CONTRACTOR_DUPLICATE_GSTIN",
					"Contractor with GSTIN " + entity.getTinNumber() + " already exists"));
		} else {
			final GstVerificationResult gstResult = requesterServicedxVerification.verifyGstin(entity.getTinNumber(), null, callerUserInfo);
			if (gstResult.isServiceAvailable()) {
				if (!gstResult.isVerified()) {
					errors.add(new ValidationError("CONTRACTOR_INVALID_GSTIN",
							StringUtils.defaultIfBlank(gstResult.getErrorMessage(), "GSTIN verification failed")));
				} else {
					if (StringUtils.isNotBlank(gstResult.getState())) {
						entity.setGstRegisteredState(gstResult.getState());
					}
					if (StringUtils.isBlank(entity.getPanNumber()) && StringUtils.isNotBlank(gstResult.getPan())) {
						entity.setPanNumber(gstResult.getPan());
					}
				}
			}
		}

		if (StringUtils.isBlank(entity.getPanNumber())) {
			errors.add(new ValidationError("CONTRACTOR_MANDATORY_FIELD_MISSING", "panNumber is mandatory"));
		} else if (!entity.getPanNumber().matches(Constants.PANNUMBER)) {
			errors.add(new ValidationError("CONTRACTOR_INVALID_FORMAT", "panNumber must match XXXXX1234X"));
		} else if (StringUtils.isNotBlank(entity.getTinNumber()) && entity.getTinNumber().length() == 15
				&& !entity.getPanNumber().equals(entity.getTinNumber().substring(2, 12))) {
			errors.add(new ValidationError("CONTRACTOR_GST_PAN_MISMATCH",
					"panNumber must match characters 3-12 of gstin"));
		} else {
			final PanVerificationResult panResult = requesterServicedxVerification.verifyPan(
					entity.getPanNumber(), null, null, callerUserInfo);
			if (panResult.isServiceAvailable() && !panResult.isVerified()) {
				errors.add(new ValidationError("CONTRACTOR_INVALID_PAN",
						StringUtils.defaultIfBlank(panResult.getErrorMessage(), "PAN verification failed")));
			}
		}

		if (StringUtils.isBlank(entity.getGstRegisteredState())) {
			errors.add(new ValidationError("CONTRACTOR_MANDATORY_FIELD_MISSING", "gstRegisteredState is mandatory"));
		}
	}

	private void validateEntityTypeRules(final Contractor entity, final List<ValidationError> errors) {
		final ContractorTypeEnum type = entity.getContractorType();
		if (type == null) {
			errors.add(new ValidationError("CONTRACTOR_MANDATORY_FIELD_MISSING", "entityType is mandatory"));
		} else if (type == ContractorTypeEnum.INDIVIDUALS) {
			entity.setRegistrationNumber(null);
			entity.setWebsiteUrl(null);
		} else if (type == ContractorTypeEnum.FIRM) {
			entity.setWebsiteUrl(null);
			if (StringUtils.isBlank(entity.getRegistrationNumber())) {
				errors.add(new ValidationError("CONTRACTOR_MANDATORY_FIELD_MISSING",
						"registrationNumber is mandatory for FIRM"));
			}
		} else if (type == ContractorTypeEnum.COMPANY) {
			if (StringUtils.isBlank(entity.getRegistrationNumber())) {
				errors.add(new ValidationError("CONTRACTOR_MANDATORY_FIELD_MISSING",
						"registrationNumber (CIN) is mandatory for COMPANY"));
			} else if (!entity.getRegistrationNumber().matches(FinancialConstants.CIN_REGEX)) {
				errors.add(new ValidationError("CONTRACTOR_INVALID_FORMAT",
						"Invalid 21-character CIN (e.g. U45200MH2010PTC012345)"));
			}
		} else if (type == ContractorTypeEnum.LLP) {
			if (StringUtils.isBlank(entity.getRegistrationNumber())) {
				errors.add(new ValidationError("CONTRACTOR_MANDATORY_FIELD_MISSING",
						"registrationNumber (LLPIN) is mandatory for LLP"));
			} else if (!entity.getRegistrationNumber().matches(FinancialConstants.LLPIN_REGEX)) {
				errors.add(new ValidationError("CONTRACTOR_INVALID_FORMAT", "Invalid LLPIN (e.g. AAB-1234)"));
			}
		}
	}

	private void validateStructuredAddress(final String line1, final String city, final String state, final String pin,
			final String prefix, final List<ValidationError> errors) {
		if (StringUtils.isBlank(line1)) {
			errors.add(new ValidationError("CONTRACTOR_MANDATORY_FIELD_MISSING", prefix + ".addressLine1 is mandatory"));
		}
		if (StringUtils.isBlank(city)) {
			errors.add(new ValidationError("CONTRACTOR_MANDATORY_FIELD_MISSING", prefix + ".city is mandatory"));
		}
		if (StringUtils.isBlank(state)) {
			errors.add(new ValidationError("CONTRACTOR_MANDATORY_FIELD_MISSING", prefix + ".state is mandatory"));
		}
		if (StringUtils.isBlank(pin)) {
			errors.add(new ValidationError("CONTRACTOR_MANDATORY_FIELD_MISSING", prefix + ".pincode is mandatory"));
		} else if (!pin.matches(FinancialConstants.PINCODE_REGEX)) {
			errors.add(new ValidationError("CONTRACTOR_INVALID_FORMAT", prefix + ".pincode must be 6 digits"));
		}
	}

	private void validateCommonContactAndBank(final Contractor entity, final boolean isLegacy,
			final UserInfo callerUserInfo, final List<ValidationError> errors) {
		if (StringUtils.isBlank(entity.getContactPerson())) {
			errors.add(new ValidationError("CONTRACTOR_MANDATORY_FIELD_MISSING", "contactPerson is mandatory"));
		}
		if (StringUtils.isBlank(entity.getMobileNumber())) {
			errors.add(new ValidationError("CONTRACTOR_MANDATORY_FIELD_MISSING", "mobileNumber is mandatory"));
		} else if (!entity.getMobileNumber().matches(FinancialConstants.MOBILE_IN_REGEX)) {
			errors.add(new ValidationError("CONTRACTOR_INVALID_FORMAT",
					"mobileNumber must be 10 digits starting with 6-9"));
		}
		if (StringUtils.isNotBlank(entity.getEmail()) && !entity.getEmail().matches(Constants.EMAIL)) {
			errors.add(new ValidationError("CONTRACTOR_INVALID_FORMAT", "Invalid email format"));
		}
		if (StringUtils.isNotBlank(entity.getFaxNumber())
				&& !entity.getFaxNumber().matches(FinancialConstants.FAX_REGEX)) {
			errors.add(new ValidationError("CONTRACTOR_INVALID_FORMAT", "Invalid faxNumber format"));
		}
		if (StringUtils.isNotBlank(entity.getWebsiteUrl())
				&& !entity.getWebsiteUrl().matches(FinancialConstants.WEBSITE_URL_REGEX)) {
			errors.add(new ValidationError("CONTRACTOR_INVALID_FORMAT", "Invalid websiteUrl format"));
		}
		if (Boolean.TRUE.equals(entity.getMsme()) && StringUtils.isBlank(entity.getUrnNumber())) {
			errors.add(new ValidationError("CONTRACTOR_MANDATORY_FIELD_MISSING", "urnNumber is mandatory when msme is true"));
		}
		if (!isLegacy) {
			if (StringUtils.isBlank(entity.getIfscCode())) {
				errors.add(new ValidationError("CONTRACTOR_MANDATORY_FIELD_MISSING", "ifscCode is mandatory"));
			} else if (!entity.getIfscCode().matches(FinancialConstants.IFSC_REGEX)) {
				errors.add(new ValidationError("CONTRACTOR_INVALID_FORMAT",
						"ifscCode must be 11 characters (4 letters + 0 + 6 alphanumerics)"));
			} else {
				final IfscLookupResult ifscResult = requesterServicedxVerification.lookupIfsc(entity.getIfscCode(), null, callerUserInfo);
				if (ifscResult.isServiceAvailable() && !ifscResult.isVerified()) {
					errors.add(new ValidationError("CONTRACTOR_INVALID_IFSC",
							StringUtils.defaultIfBlank(ifscResult.getErrorMessage(), "IFSC code not found")));
				}
			}
			if (StringUtils.isBlank(entity.getBankAccount())) {
				errors.add(new ValidationError("CONTRACTOR_MANDATORY_FIELD_MISSING", "bankAccount is mandatory"));
			} else if (!entity.getBankAccount().matches(FinancialConstants.BANK_ACCOUNT_REGEX)) {
				errors.add(new ValidationError("CONTRACTOR_INVALID_FORMAT", "bankAccount must be 9 to 18 digits"));
			}
		}
	}

	private boolean isBlacklistedOrDebarred(final EgwStatus status) {
		if (status == null || status.getCode() == null) {
			return false;
		}
		final String code = status.getCode().trim();
		return "Blacklisted".equalsIgnoreCase(code) || "Debarred".equalsIgnoreCase(code)
				|| "Blacklisted/Debarred".equalsIgnoreCase(code);
	}

	private String resolveForwardAction(final String workFlowAction) {
		final String action = StringUtils.isNotBlank(workFlowAction)
				? workFlowAction.trim()
				: FinancialConstants.BUTTONFORWARD;
		if (!FinancialConstants.BUTTONFORWARD.equalsIgnoreCase(action)) {
			throw new ValidationException(Collections.singletonList(
					new ValidationError("INVALID_WORKFLOW_ACTION",
							"Only Forward action is allowed on _create/_update")));
		}
		return FinancialConstants.BUTTONFORWARD;
	}

	private void validateVendorType(final String vendorType, final List<ValidationError> errors) {
		if (StringUtils.isBlank(vendorType) || !VENDOR_TYPE_CONTRACTOR.equalsIgnoreCase(vendorType.trim())) {
			errors.add(new ValidationError("CONTRACTOR_INVALID_VENDOR_TYPE", "vendorType must be CONTRACTOR"));
		}
	}

	private ContractorTypeEnum parseEntityType(final String value) {
		if (StringUtils.isBlank(value)) {
			return null;
		}
		final String norm = value.trim().toUpperCase();
		if ("INDIVIDUALS".equals(norm) || "INDIVIDUAL".equals(norm)) {
			return ContractorTypeEnum.INDIVIDUALS;
		}
		try {
			return ContractorTypeEnum.valueOf(norm);
		} catch (final IllegalArgumentException ex) {
			return null;
		}
	}

	private Bank resolveBank(final Integer bankId, final String bankCode, final String bankName) {
		if (bankId != null) {
			return createBankService.getById(bankId);
		}
		final List<Bank> activeBanks = createBankService.getByIsActiveTrueOrderByName();
		for (final Bank bank : activeBanks) {
			if (StringUtils.isNotBlank(bankCode) && bankCode.trim().equalsIgnoreCase(bank.getCode())) {
				return bank;
			}
			if (StringUtils.isNotBlank(bankName) && bankName.trim().equalsIgnoreCase(bank.getName())) {
				return bank;
			}
		}
		return null;
	}

	private boolean isLegacyContractor(final Contractor contractor) {
		return contractor != null && contractor.getId() != null
				&& StringUtils.isBlank(contractor.getCorrAddressLine1())
				&& StringUtils.isBlank(contractor.getPermAddressLine1())
				&& (StringUtils.isNotBlank(contractor.getCorrespondenceAddress())
						|| StringUtils.isNotBlank(contractor.getPaymentAddress()));
	}

	private ContractorContract toContract(final Contractor entity, final String tenantId) {
		final ContractorContract c = new ContractorContract();
		c.setId(entity.getId());
		c.setTenantId(tenantId);
		c.setVendorType(VENDOR_TYPE_CONTRACTOR);
		c.setCode(entity.getCode());
		c.setName(entity.getName());
		c.setPreviousName(entity.getPreviousName());
		if (entity.getContractorType() != null) {
			c.setEntityType(entity.getContractorType().name());
		}
		c.setRegistrationNumber(entity.getRegistrationNumber());
		c.setStatus(entity.getStatus() != null ? entity.getStatus().getCode() : null);
		c.setMsme(entity.getMsme());
		c.setUrnNumber(entity.getUrnNumber());
		c.setBlacklistReason(entity.getBlacklistReason());
		c.setOrderReference(entity.getOrderReference());
		c.setCreatedSource(StringUtils.isNotBlank(entity.getCreatedSource())
				? entity.getCreatedSource()
				: VendorCreatedSource.FINANCE.name());
		final String approvalStatus = StringUtils.isNotBlank(entity.getApprovalStatus())
				? entity.getApprovalStatus().trim().toUpperCase()
				: VendorApprovalStatus.APPROVED.name();
		c.setApprovalStatus(approvalStatus);
		c.setApprovalPending(VendorApprovalStatus.isPending(approvalStatus));
		if (entity.getState() != null) {
			c.setApprovalComments(entity.getState().getComments());
			if (entity.getState().getLastModifiedDate() != null) {
				c.setApprovalActionDate(entity.getState().getLastModifiedDate().getTime());
			}
		}

		if (StringUtils.isNotBlank(entity.getCorrAddressLine1()) || StringUtils.isNotBlank(entity.getCorrCity())
				|| StringUtils.isNotBlank(entity.getCorrState()) || StringUtils.isNotBlank(entity.getCorrPincode())) {
			final ContractorAddressContract corr = new ContractorAddressContract();
			corr.setAddressLine1(entity.getCorrAddressLine1());
			corr.setAddressLine2(entity.getCorrAddressLine2());
			corr.setCity(entity.getCorrCity());
			corr.setState(entity.getCorrState());
			corr.setPincode(entity.getCorrPincode());
			c.setCorrespondenceAddress(corr);
		}
		c.setSameAsCorrespondence(entity.getSameAsCorrespondence());
		if (StringUtils.isNotBlank(entity.getPermAddressLine1()) || StringUtils.isNotBlank(entity.getPermCity())
				|| StringUtils.isNotBlank(entity.getPermState()) || StringUtils.isNotBlank(entity.getPermPincode())) {
			final ContractorAddressContract perm = new ContractorAddressContract();
			perm.setAddressLine1(entity.getPermAddressLine1());
			perm.setAddressLine2(entity.getPermAddressLine2());
			perm.setCity(entity.getPermCity());
			perm.setState(entity.getPermState());
			perm.setPincode(entity.getPermPincode());
			c.setPermanentAddress(perm);
		}
		c.setLegacyCorrespondenceAddress(entity.getCorrespondenceAddress());
		c.setLegacyPermanentAddress(entity.getPaymentAddress());

		c.setContactPerson(entity.getContactPerson());
		c.setMobileNumber(entity.getMobileNumber());
		c.setEmail(entity.getEmail());
		c.setFaxNumber(entity.getFaxNumber());
		c.setWebsiteUrl(entity.getWebsiteUrl());
		c.setNarration(entity.getNarration());
		c.setGstin(entity.getTinNumber());
		c.setPanNumber(entity.getPanNumber());
		c.setGstRegisteredState(resolveGstStateName(entity.getGstRegisteredState(), entity.getTinNumber()));
		c.setEpfNumber(entity.getEpfNumber());
		c.setEsiNumber(entity.getEsiNumber());

		if (entity.getBank() != null) {
			c.setBankId(entity.getBank().getId());
			c.setBankCode(entity.getBank().getCode());
			c.setBankName(entity.getBank().getName());
		}
		c.setIfscCode(entity.getIfscCode());
		c.setBankAccount(entity.getBankAccount());

		final ContractorAuditDetails audit = new ContractorAuditDetails();
		audit.setCreatedBy(entity.getCreatedBy());
		audit.setCreatedTime(entity.getCreatedDate() != null ? entity.getCreatedDate().getTime() : null);
		audit.setLastModifiedBy(entity.getLastModifiedBy());
		audit.setLastModifiedTime(entity.getLastModifiedDate() != null ? entity.getLastModifiedDate().getTime() : null);
		c.setAuditDetails(audit);
		return c;
	}

	private String resolveGstStateName(final String gstRegisteredState, final String tinNumber) {
		if (StringUtils.isNotBlank(gstRegisteredState)) {
			return gstRegisteredState.trim().toUpperCase();
		}
		return gstRegisteredState;
	}

	private String resolveTenantId(final String queryTenantId, final String rootTenantId, final String nestedTenantId) {
		final String tenantId = StringUtils.firstNonBlank(rootTenantId, nestedTenantId, queryTenantId);
		if (StringUtils.isBlank(tenantId) || !tenantId.contains(".")) {
			throw new ApplicationRuntimeException("INVALID_TENANT: tenantId must be in format <state>.<ulb>");
		}
		return tenantId.trim();
	}

	private void setContext(final String tenantId, final RequestInfo requestInfo) {
		final String[] parts = tenantId.split("\\.");
		if (parts.length < 2 || StringUtils.isBlank(parts[1])) {
			throw new ApplicationRuntimeException("INVALID_TENANT: tenantId not formed properly");
		}
		ApplicationThreadLocals.setTenantID(parts[1]);
		if (requestInfo != null && requestInfo.getUserInfo() != null && requestInfo.getUserInfo().getId() != null) {
			ApplicationThreadLocals.setUserId(requestInfo.getUserInfo().getId());
		} else if (ApplicationThreadLocals.getUserId() == null) {
			ApplicationThreadLocals.setUserId(1L);
		}
	}

	private ContractorRestResponse buildSuccessResponse(final RequestInfo requestInfo,
			final List<ContractorContract> contractors, final int totalCount) {
		final ContractorRestResponse response = new ContractorRestResponse();
		final ResponseInfo responseInfo = MicroserviceUtils.getResponseInfo(requestInfo, HttpStatus.OK.value(), null);
		responseInfo.setStatus(ResponseInfo.StatusEnum.SUCCESSFUL.toString());
		response.setResponseInfo(responseInfo);
		response.setContractors(contractors);
		response.setTotalCount(totalCount);
		return response;
	}
}
