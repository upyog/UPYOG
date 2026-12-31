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
import org.egov.egf.masters.repository.SupplierRepository;
import org.egov.egf.masters.services.SupplierService;
import org.egov.egf.masters.services.RequesterServicedxVerification;
import org.egov.egf.masters.services.RequesterServicedxVerification.GstVerificationResult;
import org.egov.egf.masters.services.RequesterServicedxVerification.IfscLookupResult;
import org.egov.egf.masters.services.RequesterServicedxVerification.PanVerificationResult;
import org.egov.egf.web.controller.microservice.entity.ContractorAddressContract;
import org.egov.egf.web.controller.microservice.entity.ContractorAuditDetails;
import org.egov.egf.web.controller.microservice.entity.SupplierContract;
import org.egov.egf.web.controller.microservice.entity.SupplierRestRequest;
import org.egov.egf.web.controller.microservice.entity.SupplierRestResponse;
import org.egov.egf.web.controller.microservice.entity.SupplierRestSearchCriteria;
import org.egov.egf.web.controller.microservice.entity.SupplierRestSearchRequest;
import org.egov.enums.SupplierTypeEnum;
import org.egov.enums.VendorApprovalStatus;
import org.egov.enums.VendorCreatedSource;
import org.egov.infra.config.core.ApplicationThreadLocals;
import org.egov.infra.microservice.contract.Error;
import org.egov.infra.microservice.contract.ErrorResponse;
import org.egov.infra.microservice.models.RequestInfo;
import org.egov.infra.microservice.models.ResponseInfo;
import org.egov.infra.microservice.models.UserInfo;
import org.egov.infra.validation.exception.ValidationError;
import org.egov.infra.validation.exception.ValidationException;
import org.egov.infra.validation.regex.Constants;
import org.egov.model.masters.Supplier;
import org.egov.utils.FinancialConstants;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST integration controller for Works Management Supplier operations ({@code /rest/supplier}).
 *
 * <p>Reuses {@link SupplierService}, {@link SupplierRepository}, and the {@code egf_supplier} table.
 * Both {@code _create} and {@code _update} route through the Finance Inbox approval workflow
 * ({@code PENDING_CREATE} / {@code PENDING_UPDATE}); {@code _update} rejects modifications while
 * an approval is already pending and excludes the current record's ID from duplicate checks.
 * Responses expose {@code approvalStatus}, {@code approvalPending}, {@code approvalComments},
 * and {@code approvalActionDate} so Works can track status.</p>
 */
@RestController
@RequestMapping(value = "/rest/supplier", produces = MediaType.APPLICATION_JSON_VALUE)
public class SupplierRestController {

	private static final String VENDOR_TYPE_SUPPLIER = "SUPPLIER";
	private static final String GSTIN_REGEX = "^[0-9]{2}[A-Z]{5}[0-9]{4}[A-Z]{1}[1-9A-Z]{1}Z[0-9A-Z]{1}$";

	@Autowired
	private SupplierService supplierService;

	@Autowired
	private SupplierRepository supplierRepository;

	@Autowired
	private CreateBankService createBankService;

	@Autowired
	private EgwStatusHibernateDAO egwStatusHibDAO;

	@Autowired
	private RequesterServicedxVerification requesterServicedxVerification;

	@PersistenceContext
	private EntityManager entityManager;

	/**
	 * Submits a new Supplier creation request into the Finance Inbox approval workflow
	 * ({@code approvalStatus = PENDING_CREATE}, {@code status = Pending Approval}).
	 *
	 * <p>Only {@code "Forward"} (or blank, defaulting to {@code "Forward"}) is accepted for
	 * {@code workFlowAction}; any other value fails with {@code INVALID_WORKFLOW_ACTION}.</p>
	 *
	 * @param request REST request containing {@code RequestInfo}, supplier payload, and approver position
	 * @param queryTenantId optional {@code tenantId} query parameter (falls back to request/supplier tenant)
	 * @return {@link SupplierRestResponse} containing the created pending supplier
	 * @throws ValidationException if mandatory fields, formats, uniqueness checks, or workflow action fail
	 */
	@PostMapping(value = "/_create")
	public SupplierRestResponse create(@RequestBody final SupplierRestRequest request,
			@RequestParam(value = "tenantId", required = false) final String queryTenantId) {
		final SupplierContract contract = request != null ? request.getSupplier() : null;
		final String tenantId = resolveTenantId(queryTenantId, request != null ? request.getTenantId() : null,
				contract != null ? contract.getTenantId() : null);
		setContext(tenantId, request != null ? request.getRequestInfo() : null);

		final List<ValidationError> errors = new ArrayList<>();
		if (contract == null) {
			errors.add(new ValidationError("SUPPLIER_MANDATORY_FIELD_MISSING", "supplier object is mandatory"));
			throw new ValidationException(errors);
		}
		validateVendorType(contract.getVendorType(), errors);

		final Supplier entity = new Supplier();
		entity.setCreatedSource(VendorCreatedSource.WORKS.name());
		applyContractToEntity(contract, entity, false, errors);
		final UserInfo callerUserInfo = request.getRequestInfo() != null
				? request.getRequestInfo().getUserInfo() : null;
		validateForCreate(entity, callerUserInfo, errors);
		if (!errors.isEmpty()) {
			throw new ValidationException(errors);
		}

		final String action = resolveForwardAction(request.getWorkFlowAction());
		final Supplier saved = supplierService.createWithWorkflow(
				entity, request.getApprovalPosition(), request.getApprovalComent(), action);
		return buildSuccessResponse(request.getRequestInfo(),
				Collections.singletonList(toContract(saved, tenantId)), 1);
	}

	/**
	 * Searches suppliers using optional filters including a single {@code approvalStatus}
	 * ({@code PENDING}, {@code APPROVED}, or {@code REJECTED}).
	 *
	 * <p>When both {@code approvalStatus} is omitted and {@code includePending} is {@code false},
	 * approved, legacy {@code NULL}, and {@code PENDING_UPDATE} records are returned so approved
	 * suppliers with staged edits remain visible. {@code totalCount} reflects all matching rows
	 * across pages, and an invalid {@code entityType} fails with {@code SUPPLIER_INVALID_FORMAT}.</p>
	 *
	 * @param request REST search request containing {@code RequestInfo} and {@code searchCriteria}
	 * @param queryTenantId optional {@code tenantId} query parameter
	 * @return {@link SupplierRestResponse} containing matching suppliers and {@code totalCount}
	 */
	@PostMapping(value = "/_search")
	public SupplierRestResponse search(@RequestBody final SupplierRestSearchRequest request,
			@RequestParam(value = "tenantId", required = false) final String queryTenantId) {
		final SupplierRestSearchCriteria criteria = request != null && request.getSearchCriteria() != null
				? request.getSearchCriteria()
				: new SupplierRestSearchCriteria();
		final String tenantId = resolveTenantId(queryTenantId, request != null ? request.getTenantId() : null,
				criteria.getTenantId());
		setContext(tenantId, request != null ? request.getRequestInfo() : null);

		if (StringUtils.isNotBlank(criteria.getVendorType())
				&& !VENDOR_TYPE_SUPPLIER.equalsIgnoreCase(criteria.getVendorType().trim())) {
			throw new ValidationException(Collections.singletonList(
					new ValidationError("SUPPLIER_INVALID_VENDOR_TYPE", "vendorType must be SUPPLIER")));
		}

		final CriteriaBuilder cb = entityManager.getCriteriaBuilder();
		final CriteriaQuery<Supplier> cq = cb.createQuery(Supplier.class);
		final Root<Supplier> root = cq.from(Supplier.class);
		cq.select(root);

		final List<Predicate> predicates = buildSearchPredicates(cb, root, criteria);

		cq.where(predicates.toArray(new Predicate[0]));
		cq.orderBy(cb.asc(root.get("id")));

		final TypedQuery<Supplier> query = entityManager.createQuery(cq);
		final int offset = criteria.getOffset() != null && criteria.getOffset() >= 0 ? criteria.getOffset() : 0;
		final int limit = criteria.getLimit() != null && criteria.getLimit() > 0 ? Math.min(criteria.getLimit(), 200) : 50;
		query.setFirstResult(offset);
		query.setMaxResults(limit);

		final List<Supplier> results = query.getResultList();

		final CriteriaQuery<Long> countCq = cb.createQuery(Long.class);
		final Root<Supplier> countRoot = countCq.from(Supplier.class);
		countCq.select(cb.count(countRoot));
		countCq.where(buildSearchPredicates(cb, countRoot, criteria).toArray(new Predicate[0]));
		final long totalCount = entityManager.createQuery(countCq).getSingleResult();

		final List<SupplierContract> contracts = new ArrayList<>(results.size());
		for (final Supplier s : results) {
			contracts.add(toContract(s, tenantId));
		}
		return buildSuccessResponse(request != null ? request.getRequestInfo() : null, contracts, (int) totalCount);
	}

	private List<Predicate> buildSearchPredicates(final CriteriaBuilder cb, final Root<Supplier> root,
			final SupplierRestSearchCriteria criteria) {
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
			final SupplierTypeEnum typeEnum = parseEntityType(criteria.getEntityType());
			if (typeEnum == null) {
				throw new ValidationException(Collections.singletonList(
						new ValidationError("SUPPLIER_INVALID_FORMAT",
								"Invalid entityType: " + criteria.getEntityType())));
			}
			predicates.add(cb.equal(root.get("supplierType"), typeEnum));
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
	 * Stages proposed modifications to an approved Supplier inside {@code pending_payload} and
	 * forwards a {@code PENDING_UPDATE} task to the Finance Inbox.
	 *
	 * <p>Rejects updates while the supplier is already in {@code PENDING_CREATE} or {@code PENDING_UPDATE}
	 * ({@code SUPPLIER_PENDING_APPROVAL}), excludes the current record ID from duplicate code/GSTIN checks,
	 * and automatically records {@code previousName} when {@code name} changes.</p>
	 *
	 * @param request REST update request containing {@code RequestInfo}, supplier changes, and approver position
	 * @param queryTenantId optional {@code tenantId} query parameter
	 * @return {@link SupplierRestResponse} with the untouched live record and {@code approvalStatus = PENDING_UPDATE}
	 * @throws ValidationException if supplier is not found, pending approval, or validation fails
	 */
	@PostMapping(value = "/_update")
	public SupplierRestResponse update(@RequestBody final SupplierRestRequest request,
			@RequestParam(value = "tenantId", required = false) final String queryTenantId) {
		final SupplierContract contract = request != null ? request.getSupplier() : null;
		final String tenantId = resolveTenantId(queryTenantId, request != null ? request.getTenantId() : null,
				contract != null ? contract.getTenantId() : null);
		setContext(tenantId, request != null ? request.getRequestInfo() : null);

		final List<ValidationError> errors = new ArrayList<>();
		if (contract == null) {
			errors.add(new ValidationError("SUPPLIER_MANDATORY_FIELD_MISSING", "supplier object is mandatory"));
			throw new ValidationException(errors);
		}
		validateVendorType(contract.getVendorType(), errors);

		Supplier existing = null;
		if (StringUtils.isNotBlank(contract.getCode())) {
			existing = supplierRepository.findByCodeIgnoreCase(contract.getCode().trim());
		} else if (contract.getId() != null) {
			existing = supplierService.getById(contract.getId());
		} else {
			errors.add(new ValidationError("SUPPLIER_MANDATORY_FIELD_MISSING", "code is mandatory for update"));
		}
		if (!errors.isEmpty()) {
			throw new ValidationException(errors);
		}
		if (existing == null) {
			throw new ValidationException(Collections.singletonList(
					new ValidationError("SUPPLIER_NOT_FOUND", "Supplier not found for code: " + contract.getCode())));
		}
		if (VendorApprovalStatus.isPending(existing.getApprovalStatus())) {
			throw new ValidationException(Collections.singletonList(
					new ValidationError("SUPPLIER_PENDING_APPROVAL",
							"Supplier is currently Pending Approval and cannot be modified until approved.")));
		}

		final boolean isLegacy = isLegacySupplier(existing);
		final Supplier staged = copyToStaged(existing);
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
		final Supplier saved = supplierService.submitUpdateForApproval(
				existing, staged, request.getApprovalPosition(), request.getApprovalComent(), action);
		return buildSuccessResponse(request.getRequestInfo(),
				Collections.singletonList(toContract(saved, tenantId)), 1);
	}

	private Supplier copyToStaged(final Supplier existing) {
		final Supplier staged = new Supplier();
		staged.setId(existing.getId());
		staged.setCode(existing.getCode());
		staged.setName(existing.getName());
		staged.setPreviousName(existing.getPreviousName());
		staged.setSupplierType(existing.getSupplierType());
		staged.setRegistrationNumber(existing.getRegistrationNumber());
		staged.setStatus(existing.getStatus());
		staged.setBlacklistReason(existing.getBlacklistReason());
		staged.setOrderReference(existing.getOrderReference());
		staged.setMsme(existing.getMsme());
		staged.setUrnNumber(existing.getUrnNumber());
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
		return staged;
	}

	private void applyContractToEntity(final SupplierContract c, final Supplier entity, final boolean isLegacy,
			final List<ValidationError> errors) {
		if (entity.getId() == null && StringUtils.isNotBlank(c.getCode())) {
			entity.setCode(c.getCode().trim());
		}
		if (c.getName() != null) {
			entity.setName(c.getName().trim());
		}
		if (c.getEntityType() != null) {
			final SupplierTypeEnum parsed = parseEntityType(c.getEntityType());
			if (parsed == null) {
				errors.add(new ValidationError("SUPPLIER_INVALID_ENTITY_TYPE",
						"entityType must be FIRM, INDIVIDUALS, COMPANY or LLP"));
			} else {
				entity.setSupplierType(parsed);
			}
		}
		if (c.getRegistrationNumber() != null) {
			entity.setRegistrationNumber(c.getRegistrationNumber().trim().toUpperCase());
		}
		if (c.getStatus() != null) {
			final EgwStatus status = resolveStatus(c.getStatus());
			if (status == null) {
				errors.add(new ValidationError("SUPPLIER_INVALID_STATUS", "Invalid status: " + c.getStatus()));
			} else {
				entity.setStatus(status);
			}
		} else if (entity.getStatus() == null) {
			entity.setStatus(resolveStatus("Active"));
		}
		if (c.getBlacklistReason() != null) {
			entity.setBlacklistReason(c.getBlacklistReason().trim());
		}
		if (c.getOrderReference() != null) {
			entity.setOrderReference(c.getOrderReference().trim());
		}
		if (c.getMsme() != null) {
			entity.setMsme(c.getMsme());
		}
		if (c.getUrnNumber() != null) {
			entity.setUrnNumber(c.getUrnNumber().trim().toUpperCase());
		}
		if (!Boolean.TRUE.equals(entity.getMsme())) {
			entity.setUrnNumber(null);
		}
		if (c.getSameAsCorrespondence() != null) {
			entity.setSameAsCorrespondence(c.getSameAsCorrespondence());
		}
		if (c.getCorrespondenceAddress() != null) {
			final ContractorAddressContract corr = c.getCorrespondenceAddress();
			entity.setCorrAddressLine1(trimOrNull(corr.getAddressLine1()));
			entity.setCorrAddressLine2(trimOrNull(corr.getAddressLine2()));
			entity.setCorrCity(trimOrNull(corr.getCity()));
			entity.setCorrState(trimUpperOrNull(corr.getState()));
			entity.setCorrPincode(trimOrNull(corr.getPincode()));
		}
		if (Boolean.TRUE.equals(entity.getSameAsCorrespondence())) {
			entity.setPermAddressLine1(entity.getCorrAddressLine1());
			entity.setPermAddressLine2(entity.getCorrAddressLine2());
			entity.setPermCity(entity.getCorrCity());
			entity.setPermState(entity.getCorrState());
			entity.setPermPincode(entity.getCorrPincode());
		} else if (c.getPermanentAddress() != null) {
			final ContractorAddressContract perm = c.getPermanentAddress();
			entity.setPermAddressLine1(trimOrNull(perm.getAddressLine1()));
			entity.setPermAddressLine2(trimOrNull(perm.getAddressLine2()));
			entity.setPermCity(trimOrNull(perm.getCity()));
			entity.setPermState(trimUpperOrNull(perm.getState()));
			entity.setPermPincode(trimOrNull(perm.getPincode()));
		}
		if (isLegacy && c.getCorrespondenceAddress() == null && StringUtils.isNotBlank(c.getLegacyCorrespondenceAddress())) {
			entity.setCorrespondenceAddress(c.getLegacyCorrespondenceAddress().trim());
		}
		if (isLegacy && c.getPermanentAddress() == null && StringUtils.isNotBlank(c.getLegacyPermanentAddress())) {
			entity.setPaymentAddress(c.getLegacyPermanentAddress().trim());
		}
		if (c.getContactPerson() != null) {
			entity.setContactPerson(c.getContactPerson().trim());
		}
		if (c.getMobileNumber() != null) {
			entity.setMobileNumber(c.getMobileNumber().trim());
		}
		if (c.getEmail() != null) {
			entity.setEmail(trimOrNull(c.getEmail()));
		}
		if (c.getFaxNumber() != null) {
			entity.setFaxNumber(trimOrNull(c.getFaxNumber()));
		}
		if (c.getWebsiteUrl() != null) {
			entity.setWebsiteUrl(trimOrNull(c.getWebsiteUrl()));
		}
		if (c.getNarration() != null) {
			entity.setNarration(trimOrNull(c.getNarration()));
		}
		if (c.getGstin() != null) {
			final String gst = c.getGstin().trim().toUpperCase();
			entity.setTinNumber(gst);
			if (c.getPanNumber() == null && StringUtils.isBlank(entity.getPanNumber()) && gst.length() >= 12) {
				entity.setPanNumber(gst.substring(2, 12));
			}
		}
		if (c.getPanNumber() != null) {
			entity.setPanNumber(trimUpperOrNull(c.getPanNumber()));
		}
		if (c.getGstRegisteredState() != null) {
			entity.setGstRegisteredState(trimUpperOrNull(c.getGstRegisteredState()));
		}
		if (c.getEpfNumber() != null) {
			entity.setEpfNumber(trimOrNull(c.getEpfNumber()));
		}
		if (c.getEsiNumber() != null) {
			entity.setEsiNumber(trimOrNull(c.getEsiNumber()));
		}
		if (c.getBankId() != null || StringUtils.isNotBlank(c.getBankCode()) || StringUtils.isNotBlank(c.getBankName())) {
			final Bank bank = resolveBank(c.getBankId(), c.getBankCode(), c.getBankName());
			if (bank == null) {
				errors.add(new ValidationError("SUPPLIER_INVALID_BANK", "Bank not found"));
			} else {
				entity.setBank(bank);
			}
		}
		if (c.getIfscCode() != null) {
			entity.setIfscCode(trimUpperOrNull(c.getIfscCode()));
		}
		if (c.getBankAccount() != null) {
			entity.setBankAccount(trimOrNull(c.getBankAccount()));
		}
		supplierService.populateLegacyAddresses(entity);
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
		if (StringUtils.isNotBlank(vendorType) && !VENDOR_TYPE_SUPPLIER.equalsIgnoreCase(vendorType.trim())) {
			errors.add(new ValidationError("SUPPLIER_INVALID_VENDOR_TYPE", "vendorType must be SUPPLIER"));
		}
	}

	private void validateForCreate(final Supplier entity, final UserInfo callerUserInfo,
			final List<ValidationError> errors) {
		if (StringUtils.isBlank(entity.getCode())) {
			errors.add(new ValidationError("SUPPLIER_MANDATORY_FIELD_MISSING", "code is mandatory"));
		} else {
			final boolean duplicateCode = entity.getId() == null
					? supplierRepository.existsByCodeIgnoreCase(entity.getCode())
					: supplierRepository.existsByCodeIgnoreCaseAndIdNot(entity.getCode(), entity.getId());
			if (duplicateCode) {
				errors.add(new ValidationError("SUPPLIER_DUPLICATE_CODE",
						"Supplier code already exists: " + entity.getCode()));
			}
		}
		if (StringUtils.isBlank(entity.getName())) {
			errors.add(new ValidationError("SUPPLIER_MANDATORY_FIELD_MISSING", "name is mandatory"));
		}
		if (entity.getSupplierType() == null) {
			errors.add(new ValidationError("SUPPLIER_MANDATORY_FIELD_MISSING", "entityType is mandatory"));
		} else {
			validateEntityTypeRegistration(entity, errors);
		}
		if (entity.getStatus() == null) {
			errors.add(new ValidationError("SUPPLIER_MANDATORY_FIELD_MISSING", "status is mandatory"));
		} else if (isBlacklistedOrDebarred(entity.getStatus())) {
			if (StringUtils.isBlank(entity.getBlacklistReason())) {
				errors.add(new ValidationError("SUPPLIER_MANDATORY_FIELD_MISSING",
						"blacklistReason is mandatory when status is Blacklisted/Debarred"));
			}
			if (StringUtils.isBlank(entity.getOrderReference())) {
				errors.add(new ValidationError("SUPPLIER_MANDATORY_FIELD_MISSING",
						"orderReference is mandatory when status is Blacklisted/Debarred"));
			}
		}
		if (Boolean.TRUE.equals(entity.getMsme()) && StringUtils.isBlank(entity.getUrnNumber())) {
			errors.add(new ValidationError("SUPPLIER_MANDATORY_FIELD_MISSING", "urnNumber is mandatory when msme is true"));
		}
		validateAddress(entity.getCorrAddressLine1(), entity.getCorrCity(), entity.getCorrState(),
				entity.getCorrPincode(), "correspondenceAddress", errors);
		validateAddress(entity.getPermAddressLine1(), entity.getPermCity(), entity.getPermState(),
				entity.getPermPincode(), "permanentAddress", errors);
		if (StringUtils.isBlank(entity.getContactPerson())) {
			errors.add(new ValidationError("SUPPLIER_MANDATORY_FIELD_MISSING", "contactPerson is mandatory"));
		}
		if (StringUtils.isBlank(entity.getMobileNumber())
				|| !entity.getMobileNumber().matches(FinancialConstants.MOBILE_IN_REGEX)) {
			errors.add(new ValidationError("SUPPLIER_INVALID_FORMAT", "mobileNumber must be 10 digits starting 6-9"));
		}
		validateStatutoryAndBank(entity, false, callerUserInfo, errors);
	}

	private void validateForUpdate(final Supplier entity, final boolean isLegacy, final UserInfo callerUserInfo,
			final List<ValidationError> errors) {
		if (!isLegacy) {
			validateForCreate(entity, callerUserInfo, errors);
			return;
		}
		if (StringUtils.isBlank(entity.getName())) {
			errors.add(new ValidationError("SUPPLIER_MANDATORY_FIELD_MISSING", "name is mandatory"));
		}
		if (entity.getStatus() != null && isBlacklistedOrDebarred(entity.getStatus())) {
			if (StringUtils.isBlank(entity.getBlacklistReason())) {
				errors.add(new ValidationError("SUPPLIER_MANDATORY_FIELD_MISSING",
						"blacklistReason is mandatory when status is Blacklisted/Debarred"));
			}
			if (StringUtils.isBlank(entity.getOrderReference())) {
				errors.add(new ValidationError("SUPPLIER_MANDATORY_FIELD_MISSING",
						"orderReference is mandatory when status is Blacklisted/Debarred"));
			}
		}
		if (Boolean.TRUE.equals(entity.getMsme()) && StringUtils.isBlank(entity.getUrnNumber())) {
			errors.add(new ValidationError("SUPPLIER_MANDATORY_FIELD_MISSING", "urnNumber is mandatory when msme is true"));
		}
		if (StringUtils.isNotBlank(entity.getMobileNumber())
				&& !entity.getMobileNumber().matches(FinancialConstants.MOBILE_IN_REGEX)) {
			errors.add(new ValidationError("SUPPLIER_INVALID_FORMAT", "mobileNumber must be 10 digits starting 6-9"));
		}
		validateStatutoryAndBank(entity, true, callerUserInfo, errors);
	}

	private void validateEntityTypeRegistration(final Supplier entity, final List<ValidationError> errors) {
		final SupplierTypeEnum type = entity.getSupplierType();
		if (type == SupplierTypeEnum.INDIVIDUALS) {
			entity.setRegistrationNumber(null);
			entity.setWebsiteUrl(null);
		} else if (type == SupplierTypeEnum.FIRM) {
			entity.setWebsiteUrl(null);
			if (StringUtils.isBlank(entity.getRegistrationNumber())) {
				errors.add(new ValidationError("SUPPLIER_MANDATORY_FIELD_MISSING",
						"registrationNumber is mandatory for FIRM"));
			}
		} else if (type == SupplierTypeEnum.COMPANY) {
			if (StringUtils.isBlank(entity.getRegistrationNumber())
					|| !entity.getRegistrationNumber().matches(FinancialConstants.CIN_REGEX)) {
				errors.add(new ValidationError("SUPPLIER_INVALID_FORMAT",
						"Valid 21-character CIN is mandatory for COMPANY"));
			}
		} else if (type == SupplierTypeEnum.LLP) {
			if (StringUtils.isBlank(entity.getRegistrationNumber())
					|| !entity.getRegistrationNumber().matches(FinancialConstants.LLPIN_REGEX)) {
				errors.add(new ValidationError("SUPPLIER_INVALID_FORMAT",
						"Valid LLPIN (e.g. AAB-1234) is mandatory for LLP"));
			}
		}
	}

	private void validateAddress(final String line1, final String city, final String state, final String pincode,
			final String blockName, final List<ValidationError> errors) {
		if (StringUtils.isBlank(line1) || StringUtils.isBlank(city) || StringUtils.isBlank(state)
				|| StringUtils.isBlank(pincode)) {
			errors.add(new ValidationError("SUPPLIER_MANDATORY_FIELD_MISSING",
					blockName + " line1, city, state and pincode are mandatory"));
		} else if (!pincode.matches(FinancialConstants.PINCODE_REGEX)) {
			errors.add(new ValidationError("SUPPLIER_INVALID_FORMAT", blockName + " pincode must be 6 digits"));
		}
	}

	private void validateStatutoryAndBank(final Supplier entity, final boolean isLegacy,
			final UserInfo callerUserInfo, final List<ValidationError> errors) {
		if (StringUtils.isNotBlank(entity.getTinNumber()) && !"NIL".equalsIgnoreCase(entity.getTinNumber())) {
			if (!isLegacy && !entity.getTinNumber().matches(GSTIN_REGEX)) {
				errors.add(new ValidationError("SUPPLIER_INVALID_FORMAT", "Invalid 15-character GSTIN"));
			}
			final boolean duplicateGstin = entity.getId() == null
					? supplierRepository.existsByTinNumberIgnoreCase(entity.getTinNumber())
					: supplierRepository.existsByTinNumberIgnoreCaseAndIdNot(entity.getTinNumber(), entity.getId());
			if (duplicateGstin) {
				errors.add(new ValidationError("SUPPLIER_DUPLICATE_GSTIN",
						"GSTIN already exists: " + entity.getTinNumber()));
			} else if (!isLegacy) {
				final GstVerificationResult gstResult = requesterServicedxVerification.verifyGstin(entity.getTinNumber(), null, callerUserInfo);
				if (gstResult.isServiceAvailable()) {
					if (!gstResult.isVerified()) {
						errors.add(new ValidationError("SUPPLIER_INVALID_GSTIN",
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
		}
		if (StringUtils.isNotBlank(entity.getPanNumber())) {
			if (!entity.getPanNumber().matches(Constants.PANNUMBER)) {
				errors.add(new ValidationError("SUPPLIER_INVALID_FORMAT", "Invalid PAN format (XXXXX1234X)"));
			} else if (StringUtils.isNotBlank(entity.getTinNumber()) && entity.getTinNumber().length() == 15
					&& !entity.getPanNumber().equals(entity.getTinNumber().substring(2, 12))) {
				errors.add(new ValidationError("SUPPLIER_GSTIN_PAN_MISMATCH",
						"PAN must match characters 3-12 of GSTIN"));
			} else if (!isLegacy) {
				final PanVerificationResult panResult = requesterServicedxVerification.verifyPan(
						entity.getPanNumber(), null, null, callerUserInfo);
				if (panResult.isServiceAvailable() && !panResult.isVerified()) {
					errors.add(new ValidationError("SUPPLIER_INVALID_PAN",
							StringUtils.defaultIfBlank(panResult.getErrorMessage(), "PAN verification failed")));
				}
			}
		}
		if (StringUtils.isNotBlank(entity.getIfscCode())) {
			if (!entity.getIfscCode().matches(FinancialConstants.IFSC_REGEX)) {
				errors.add(new ValidationError("SUPPLIER_INVALID_FORMAT", "Invalid 11-character IFSC code"));
			} else if (!isLegacy) {
				final IfscLookupResult ifscResult = requesterServicedxVerification.lookupIfsc(entity.getIfscCode(), null, callerUserInfo);
				if (ifscResult.isServiceAvailable() && !ifscResult.isVerified()) {
					errors.add(new ValidationError("SUPPLIER_INVALID_IFSC",
							StringUtils.defaultIfBlank(ifscResult.getErrorMessage(), "IFSC code not found")));
				}
			}
		}
		if (StringUtils.isNotBlank(entity.getBankAccount())
				&& !entity.getBankAccount().matches(FinancialConstants.BANK_ACCOUNT_REGEX)) {
			errors.add(new ValidationError("SUPPLIER_INVALID_FORMAT", "Bank account must be 9 to 18 digits"));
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

	private SupplierTypeEnum parseEntityType(final String value) {
		if (StringUtils.isBlank(value)) {
			return null;
		}
		final String norm = value.trim().toUpperCase();
		if ("INDIVIDUAL".equals(norm) || "INDIVIDUALS".equals(norm)) {
			return SupplierTypeEnum.INDIVIDUALS;
		}
		for (final SupplierTypeEnum t : SupplierTypeEnum.values()) {
			if (t.name().equalsIgnoreCase(norm)) {
				return t;
			}
		}
		return null;
	}

	private EgwStatus resolveStatus(final String statusCode) {
		if (StringUtils.isBlank(statusCode)) {
			return null;
		}
		final List<EgwStatus> statuses = egwStatusHibDAO
				.getStatusByModule(FinancialConstants.STATUS_MODULE_NAME_SUPPLIER);
		if (statuses != null) {
			for (final EgwStatus s : statuses) {
				if (s.getCode() != null && s.getCode().equalsIgnoreCase(statusCode.trim())) {
					return s;
				}
			}
		}
		return null;
	}

	private Bank resolveBank(final Integer bankId, final String bankCode, final String bankName) {
		final List<Bank> banks = createBankService.getByIsActiveTrueOrderByName();
		if (banks == null) {
			return null;
		}
		for (final Bank bank : banks) {
			if (bankId != null && bankId.equals(bank.getId())) {
				return bank;
			}
			if (StringUtils.isNotBlank(bankCode) && bankCode.trim().equalsIgnoreCase(bank.getCode())) {
				return bank;
			}
			if (StringUtils.isNotBlank(bankName) && bankName.trim().equalsIgnoreCase(bank.getName())) {
				return bank;
			}
		}
		return null;
	}

	private boolean isLegacySupplier(final Supplier supplier) {
		return supplier != null && supplier.getId() != null
				&& StringUtils.isBlank(supplier.getCorrAddressLine1())
				&& StringUtils.isBlank(supplier.getPermAddressLine1())
				&& (StringUtils.isNotBlank(supplier.getCorrespondenceAddress())
						|| StringUtils.isNotBlank(supplier.getPaymentAddress()));
	}

	private SupplierContract toContract(final Supplier entity, final String tenantId) {
		final SupplierContract c = new SupplierContract();
		c.setId(entity.getId());
		c.setTenantId(tenantId);
		c.setVendorType(VENDOR_TYPE_SUPPLIER);
		c.setCode(entity.getCode());
		c.setName(entity.getName());
		c.setPreviousName(entity.getPreviousName());
		if (entity.getSupplierType() != null) {
			c.setEntityType(entity.getSupplierType().name());
		}
		c.setRegistrationNumber(entity.getRegistrationNumber());
		c.setStatus(entity.getStatus() != null ? entity.getStatus().getCode() : null);
		c.setBlacklistReason(entity.getBlacklistReason());
		c.setOrderReference(entity.getOrderReference());
		c.setMsme(entity.getMsme());
		c.setUrnNumber(entity.getUrnNumber());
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
		c.setGstRegisteredState(entity.getGstRegisteredState());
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

	private String resolveTenantId(final String queryTenantId, final String requestTenantId,
			final String bodyTenantId) {
		if (StringUtils.isNotBlank(queryTenantId)) {
			return queryTenantId.trim();
		}
		if (StringUtils.isNotBlank(requestTenantId)) {
			return requestTenantId.trim();
		}
		if (StringUtils.isNotBlank(bodyTenantId)) {
			return bodyTenantId.trim();
		}
		return ApplicationThreadLocals.getTenantID();
	}

	private void setContext(final String tenantId, final RequestInfo requestInfo) {
		if (StringUtils.isNotBlank(tenantId)) {
			ApplicationThreadLocals.setTenantID(tenantId);
		}
		if (requestInfo != null && requestInfo.getUserInfo() != null && requestInfo.getUserInfo().getId() != null) {
			ApplicationThreadLocals.setUserId(requestInfo.getUserInfo().getId());
		} else if (ApplicationThreadLocals.getUserId() == null) {
			ApplicationThreadLocals.setUserId(1L);
		}
	}

	private SupplierRestResponse buildSuccessResponse(final RequestInfo requestInfo,
			final List<SupplierContract> suppliers, final int totalCount) {
		final SupplierRestResponse resp = new SupplierRestResponse();
		final ResponseInfo ri = new ResponseInfo();
		ri.setApiId(requestInfo != null ? requestInfo.getApiId() : "Rainmaker");
		ri.setVer(requestInfo != null ? requestInfo.getVer() : ".01");
		ri.setTs(new Date().toString());
		ri.setResMsgId(requestInfo != null ? requestInfo.getMsgId() : null);
		ri.setStatus("SUCCESSFUL");
		resp.setResponseInfo(ri);
		resp.setSuppliers(suppliers);
		resp.setTotalCount(totalCount);
		return resp;
	}

	private String trimOrNull(final String s) {
		return StringUtils.isNotBlank(s) ? s.trim() : null;
	}

	private String trimUpperOrNull(final String s) {
		return StringUtils.isNotBlank(s) ? s.trim().toUpperCase() : null;
	}

	@ExceptionHandler(ValidationException.class)
	@ResponseStatus(HttpStatus.BAD_REQUEST)
	@ResponseBody
	public ErrorResponse handleValidationException(final ValidationException ex) {
		final ErrorResponse resp = new ErrorResponse();
		final List<Error> list = new ArrayList<>();
		if (ex.getErrors() != null) {
			for (final ValidationError ve : ex.getErrors()) {
				final Error err = new Error();
				err.setCode(400);
				err.setMessage(ve.getKey());
				err.setDescription(ve.getMessage());
				list.add(err);
			}
		}
		resp.setErrors(list);
		return resp;
	}
}
