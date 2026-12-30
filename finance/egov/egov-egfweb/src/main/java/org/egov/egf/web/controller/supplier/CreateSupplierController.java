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
package org.egov.egf.web.controller.supplier;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import jakarta.validation.Valid;

import org.apache.commons.lang3.StringUtils;
import org.egov.commons.EgwStatus;
import org.egov.commons.dao.EgwStatusHibernateDAO;
import org.egov.egf.commons.bank.service.CreateBankService;
import org.egov.egf.masters.services.SupplierService;
import org.egov.egf.masters.services.RequesterServicedxVerification;
import org.egov.egf.masters.services.RequesterServicedxVerification.GstVerificationResult;
import org.egov.egf.masters.services.RequesterServicedxVerification.IfscLookupResult;
import org.egov.egf.masters.services.RequesterServicedxVerification.PanVerificationResult;
import org.egov.egf.web.adaptor.SupplierJsonAdaptor;
import org.egov.eis.web.contract.WorkflowContainer;
import org.egov.eis.web.controller.workflow.GenericWorkFlowController;
import org.egov.enums.SupplierTypeEnum;
import org.egov.enums.VendorApprovalStatus;
import org.egov.enums.VendorCreatedSource;
import org.egov.infra.validation.SanitizeHtml;
import org.egov.infra.validation.exception.ValidationError;
import org.egov.infra.validation.exception.ValidationException;
import org.egov.infra.validation.regex.Constants;
import org.egov.infra.workflow.entity.StateHistory;
import org.egov.model.masters.Supplier;
import org.egov.model.masters.SupplierSearchRequest;
import org.egov.utils.FinancialConstants;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.MessageSource;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

/**
 * @author venki
 */

@Controller
@RequestMapping(value = "/supplier")
public class CreateSupplierController extends GenericWorkFlowController {

	private static final String STR_SUPPLIER = "supplier";
	private static final String STR_SUPPLIER_SEARCH_REQUEST = "supplierSearchRequest";
	private static final String NEW = "supplier-new";
	private static final String RESULT = "supplier-result";
	private static final String EDIT = "supplier-edit";
	private static final String VIEW = "supplier-view";
	private static final String INBOX = "supplier-inbox";
	private static final String SEARCH = "supplier-search";
	private static final String GSTIN_REGEX = "^[0-9]{2}[A-Z]{5}[0-9]{4}[A-Z]{1}[1-9A-Z]{1}Z[0-9A-Z]{1}$";

	private static final List<String> STATES_UT_LIST = Collections.unmodifiableList(Arrays.asList(
			"ANDAMAN AND NICOBAR ISLANDS", "ANDHRA PRADESH", "ARUNACHAL PRADESH", "ASSAM", "BIHAR",
			"CHANDIGARH", "CHHATTISGARH", "DADRA AND NAGAR HAVELI AND DAMAN AND DIU", "DELHI", "GOA",
			"GUJARAT", "HARYANA", "HIMACHAL PRADESH", "JAMMU AND KASHMIR", "JHARKHAND", "KARNATAKA",
			"KERALA", "LADAKH", "LAKSHADWEEP", "MADHYA PRADESH", "MAHARASHTRA", "MANIPUR", "MEGHALAYA",
			"MIZORAM", "NAGALAND", "ODISHA", "PUDUCHERRY", "PUNJAB", "RAJASTHAN", "SIKKIM", "TAMIL NADU",
			"TELANGANA", "TRIPURA", "UTTAR PRADESH", "UTTARAKHAND", "WEST BENGAL"));

	@Autowired
	private CreateBankService createBankService;

	@Autowired
	private EgwStatusHibernateDAO egwStatusHibDAO;

	@Autowired
	private SupplierService supplierService;

	@Autowired
	private RequesterServicedxVerification requesterServicedxVerification;

	@Autowired
	private MessageSource messageSource;

	@InitBinder
	public void initBinder(final WebDataBinder binder) {
		binder.setDisallowedFields("id");
	}

	private void prepareNewForm(final Model model) {
		model.addAttribute("banks", createBankService.getByIsActiveTrueOrderByName());
		final List<EgwStatus> allStatuses = egwStatusHibDAO
				.getStatusByModule(FinancialConstants.STATUS_MODULE_NAME_SUPPLIER);
		final List<EgwStatus> filteredStatuses = new ArrayList<>();
		if (allStatuses != null) {
			for (final EgwStatus st : allStatuses) {
				if (st != null && st.getCode() != null && ("Active".equalsIgnoreCase(st.getCode())
						|| "InActive".equalsIgnoreCase(st.getCode())
						|| "Blacklisted/Debarred".equalsIgnoreCase(st.getCode()))) {
					filteredStatuses.add(st);
				}
			}
		}
		model.addAttribute("statuses", filteredStatuses);
		model.addAttribute("states", STATES_UT_LIST);
	}

	/**
	 * Populates workflow matrix attributes, state history, and {@code currentState} for Supplier forms.
	 * Passes {@code null} when the prior workflow has completed ({@code END}) so modifications start
	 * a fresh matrix lookup for approver designations.
	 *
	 * @param model Spring MVC model
	 * @param supplier supplier entity whose workflow state is being prepared
	 */
	private void prepareSupplierWorkflow(final Model model, final Supplier supplier) {
		final WorkflowContainer container = new WorkflowContainer();
		prepareWorkflow(model, supplier, container);
		model.addAttribute("stateType", supplier.getClass().getSimpleName());
		model.addAttribute("currentState",
				supplier.getCurrentState() != null && !supplier.transitionCompleted()
						? supplier.getCurrentState().getValue()
						: null);
		if (supplier.getState() != null) {
			final List<StateHistory> history = supplier.getStateHistory();
			model.addAttribute("workflowHistory", history);
		}
	}

	@PostMapping(value = "/newform")
	public String showNewForm(@ModelAttribute(STR_SUPPLIER) final Supplier supplier, final Model model) {
		prepareNewForm(model);
		final Supplier newSupplier = new Supplier();
		newSupplier.setSupplierType(SupplierTypeEnum.FIRM);
		prepareSupplierWorkflow(model, newSupplier);
		model.addAttribute(STR_SUPPLIER, newSupplier);
		return NEW;
	}

	@PostMapping(value = "/create")
	public String create(@Valid @ModelAttribute final Supplier supplier, final BindingResult errors,
			@RequestParam(value = "approvalPosition", required = false) final Long approvalPosition,
			@RequestParam(value = "approvalComent", required = false) final String approvalComent,
			@RequestParam(value = "workFlowAction", required = false) final String workFlowAction,
			final Model model, final RedirectAttributes redirectAttrs) throws IOException {

		prepareSupplierForCreate(supplier);
		supplier.setCreatedSource(VendorCreatedSource.FINANCE.name());
		validateSupplierCreate(supplier, errors);

		if (errors.hasErrors()) {
			prepareNewForm(model);
			prepareSupplierWorkflow(model, supplier);
			return NEW;
		}

		if (approvalPosition == null) {
			errors.reject("workflow.approver.required", "Approver is mandatory to forward for approval");
			prepareNewForm(model);
			prepareSupplierWorkflow(model, supplier);
			return NEW;
		}
		try {
			final String action = StringUtils.isNotBlank(workFlowAction)
					? workFlowAction
					: FinancialConstants.BUTTONFORWARD;
			supplierService.createWithWorkflow(supplier, approvalPosition, approvalComent, action);
			redirectAttrs.addFlashAttribute("message", "Supplier created and forwarded for approval");
		} catch (final ValidationException ex) {
			bindValidationException(ex, errors);
			prepareNewForm(model);
			prepareSupplierWorkflow(model, supplier);
			return NEW;
		}

		return "redirect:/supplier/result/" + supplier.getId() + "/create";
	}

	/**
	 * Opens the Supplier Modify screen, blocking edits while {@code PENDING_CREATE} or {@code PENDING_UPDATE}
	 * and prefilling {@code previousName} with the current supplier name.
	 *
	 * @param id supplier primary key
	 * @param model Spring MVC model
	 * @param redirectAttrs flash attributes used when redirecting pending records to View
	 * @return {@code supplier-edit} view name, or redirect to read-only View if pending approval
	 */
	@GetMapping(value = "/edit/{id}")
	public String edit(@PathVariable("id") final Long id, final Model model, final RedirectAttributes redirectAttrs) {
		final Supplier supplier = supplierService.getById(id);
		if (supplier != null && isPendingApproval(supplier.getApprovalStatus())) {
			redirectAttrs.addFlashAttribute("warningMessage", getPendingApprovalMessage(supplier.getApprovalStatus()));
			return "redirect:/supplier/result/" + supplier.getId() + "/view";
		}
		final boolean isLegacyRecord = isLegacySupplier(supplier);
		prepareSupplierForEditView(supplier, true);
		if (supplier != null) {
			supplier.setPreviousName(supplier.getName());
		}
		prepareNewForm(model);
		prepareSupplierWorkflow(model, supplier);
		model.addAttribute("isLegacyRecord", isLegacyRecord);
		model.addAttribute(STR_SUPPLIER, supplier);
		return EDIT;
	}

	@PostMapping(value = "/update/{id}")
	public String update(@PathVariable("id") final Long id, @Valid @ModelAttribute final Supplier supplier,
			final BindingResult errors,
			@RequestParam(value = "approvalPosition", required = false) final Long approvalPosition,
			@RequestParam(value = "approvalComent", required = false) final String approvalComent,
			@RequestParam(value = "workFlowAction", required = false) final String workFlowAction,
			final Model model, final RedirectAttributes redirectAttrs) {
		final Supplier existing = id != null ? supplierService.getById(id) : null;
		if (existing == null) {
			errors.reject("supplier.not.found", "Supplier record not found");
			prepareNewForm(model);
			model.addAttribute("isLegacyRecord", false);
			return EDIT;
		}
		if (isPendingApproval(existing.getApprovalStatus())) {
			redirectAttrs.addFlashAttribute("warningMessage", getPendingApprovalMessage(existing.getApprovalStatus()));
			return "redirect:/supplier/result/" + existing.getId() + "/view";
		}
		supplier.setId(existing.getId());
		final boolean isLegacyRecord = isLegacySupplier(existing);
		prepareSupplierForUpdate(supplier, existing, isLegacyRecord);
		validateSupplierUpdate(supplier, existing, isLegacyRecord, errors);
		if (errors.hasErrors()) {
			prepareNewForm(model);
			prepareSupplierWorkflow(model, existing);
			model.addAttribute("isLegacyRecord", isLegacyRecord);
			return EDIT;
		}
		if (approvalPosition == null) {
			errors.reject("workflow.approver.required", "Approver is mandatory to forward for approval");
			prepareNewForm(model);
			prepareSupplierWorkflow(model, existing);
			model.addAttribute("isLegacyRecord", isLegacyRecord);
			return EDIT;
		}
		try {
			final String action = StringUtils.isNotBlank(workFlowAction)
					? workFlowAction
					: FinancialConstants.BUTTONFORWARD;
			supplierService.submitUpdateForApproval(existing, supplier, approvalPosition, approvalComent, action);
			redirectAttrs.addFlashAttribute("message", "Supplier modification forwarded for approval");
		} catch (final ValidationException ex) {
			bindValidationException(ex, errors);
			prepareNewForm(model);
			prepareSupplierWorkflow(model, existing);
			model.addAttribute("isLegacyRecord", isLegacyRecord);
			return EDIT;
		}
		return "redirect:/supplier/result/" + supplier.getId() + "/view";
	}

	/**
	 * Displays the Finance Inbox approval screen for a pending Supplier create or modification request.
	 * For {@code PENDING_UPDATE}, deserializes {@code pending_payload} into {@code proposedSupplier}
	 * so approvers review the proposed changes before approving.
	 *
	 * @param id supplier primary key
	 * @param model Spring MVC model
	 * @return {@code supplier-inbox} view name
	 */
	@GetMapping(value = "/inbox/{id}")
	public String inbox(@PathVariable("id") final Long id, final Model model) {
		final Supplier supplier = supplierService.getById(id);
		if (supplier == null) {
			return SEARCH;
		}
		if (VendorApprovalStatus.REJECTED.name().equalsIgnoreCase(supplier.getApprovalStatus())) {
			final Supplier editable = StringUtils.isNotBlank(supplier.getPendingPayload())
					? supplierService.deserializePendingPayload(supplier.getPendingPayload())
					: supplier;
			if (editable != supplier) {
				editable.setId(supplier.getId());
				editable.setCode(supplier.getCode());
				editable.setApprovalStatus(supplier.getApprovalStatus());
			}
			final boolean isLegacyRecord = isLegacySupplier(supplier);
			prepareSupplierForEditView(editable, true);
			editable.setPreviousName(supplier.getName());
			prepareNewForm(model);
			prepareSupplierWorkflow(model, supplier);
			model.addAttribute("isLegacyRecord", isLegacyRecord);
			model.addAttribute(STR_SUPPLIER, editable);
			return EDIT;
		}
		prepareSupplierForEditView(supplier, false);
		prepareNewForm(model);
		prepareSupplierWorkflow(model, supplier);
		if (VendorApprovalStatus.PENDING_UPDATE.name().equalsIgnoreCase(supplier.getApprovalStatus())
				&& StringUtils.isNotBlank(supplier.getPendingPayload())) {
			final Supplier proposed = supplierService.deserializePendingPayload(supplier.getPendingPayload());
			if (proposed != null) {
				proposed.setCode(supplier.getCode());
				prepareSupplierForEditView(proposed, false);
			}
			model.addAttribute("proposedSupplier", proposed);
		}
		model.addAttribute(STR_SUPPLIER, supplier);
		return INBOX;
	}

	/**
	 * Processes approval actions submitted from the Supplier Inbox screen.
	 * Reject flow is currently guarded/disabled until formally enabled.
	 *
	 * @param id supplier primary key
	 * @param supplier bound form model
	 * @param approvalPosition optional next approver HRMS position ID
	 * @param approvalComent approver remarks
	 * @param workFlowAction submitted workflow action (e.g., {@code Approve})
	 * @param redirectAttrs flash attributes for status banners
	 * @return redirect to the Supplier result/view page (or back to inbox if rejected while disabled)
	 */
	@PostMapping(value = "/inbox/{id}")
	public String processInbox(@PathVariable("id") final Long id,
			@ModelAttribute(STR_SUPPLIER) final Supplier supplier,
			final BindingResult errors,
			@RequestParam(value = "approvalPosition", required = false) final Long approvalPosition,
			@RequestParam(value = "approvalComent", required = false) final String approvalComent,
			@RequestParam(value = "workFlowAction", required = false) final String workFlowAction,
			final Model model,
			final RedirectAttributes redirectAttrs) {
		if (FinancialConstants.BUTTONREJECT.equalsIgnoreCase(workFlowAction)) {
			redirectAttrs.addFlashAttribute("warningMessage", "Reject flow is currently disabled. Only Approve is allowed.");
			return "redirect:/supplier/inbox/" + id;
		}
		if (FinancialConstants.BUTTONFORWARD.equalsIgnoreCase(workFlowAction)) {
			final Supplier existing = supplierService.getById(id);
			if (existing == null) {
				return SEARCH;
			}
			final boolean isLegacyRecord = isLegacySupplier(existing);
			supplier.setId(existing.getId());
			prepareSupplierForUpdate(supplier, existing, isLegacyRecord);
			validateSupplierUpdate(supplier, existing, isLegacyRecord, errors);
			if (errors.hasErrors()) {
				prepareNewForm(model);
				prepareSupplierWorkflow(model, existing);
				model.addAttribute("isLegacyRecord", isLegacyRecord);
				return EDIT;
			}
		}
		final Supplier updated = supplierService.processWorkflowAction(
				id, supplier, approvalPosition, approvalComent, workFlowAction);
		if (FinancialConstants.BUTTONAPPROVE.equalsIgnoreCase(workFlowAction)) {
			redirectAttrs.addFlashAttribute("message", "Supplier approved successfully");
		} else if (FinancialConstants.BUTTONREJECT.equalsIgnoreCase(workFlowAction)) {
			redirectAttrs.addFlashAttribute("message", "Supplier rejected and sent back to initiator");
		} else if (FinancialConstants.BUTTONCANCEL.equalsIgnoreCase(workFlowAction)) {
			redirectAttrs.addFlashAttribute("message", "Supplier workflow cancelled");
		} else {
			redirectAttrs.addFlashAttribute("message", "Supplier forwarded for approval");
		}
		return "redirect:/supplier/result/" + (updated != null ? updated.getId() : id) + "/view";
	}

	private boolean isPendingApproval(final String approvalStatus) {
		return VendorApprovalStatus.isPending(approvalStatus);
	}

	private String getPendingApprovalMessage(final String approvalStatus) {
		if (VendorApprovalStatus.PENDING_UPDATE.name().equalsIgnoreCase(approvalStatus)) {
			return "This supplier has a modification request Pending Approval and cannot be modified until it is approved.";
		}
		return "This supplier is currently Pending Approval and cannot be modified until it is approved.";
	}

	@GetMapping(value = "/view/{id}")
	public String view(@PathVariable("id") final Long id, final Model model) {
		final Supplier supplier = supplierService.getById(id);
		prepareSupplierForEditView(supplier, false);
		prepareNewForm(model);
		model.addAttribute(STR_SUPPLIER, supplier);
		model.addAttribute("mode", "view");
		return VIEW;
	}

	@PostMapping(value = "/search/{mode}")
	public String search(@PathVariable("mode") @SanitizeHtml final String mode, final Model model) {
		final SupplierSearchRequest supplierSearchRequest = new SupplierSearchRequest();
		prepareNewForm(model);
		model.addAttribute(STR_SUPPLIER_SEARCH_REQUEST, supplierSearchRequest);
		return SEARCH;

	}

	@PostMapping(value = "/ajaxsearch/{mode}", produces = MediaType.TEXT_PLAIN_VALUE)
	@ResponseBody
	public String ajaxsearch(@PathVariable("mode") @SanitizeHtml final String mode, final Model model,
			@Valid @ModelAttribute final SupplierSearchRequest supplierSearchRequest) {
		final List<Supplier> searchResultList = supplierService.search(supplierSearchRequest);
		return new StringBuilder("{ \"data\":").append(toSearchResultJson(searchResultList)).append("}").toString();
	}

	public Object toSearchResultJson(final Object object) {
		final GsonBuilder gsonBuilder = new GsonBuilder();
		final Gson gson = gsonBuilder.registerTypeAdapter(Supplier.class, new SupplierJsonAdaptor()).create();
		return gson.toJson(object);
	}

	@GetMapping(value = "/result/{id}/{mode}")
	public String result(@PathVariable("id") final Long id, @PathVariable("mode") @SanitizeHtml final String mode,
			final Model model) {
		final Supplier supplier = supplierService.getById(id);
		prepareSupplierForEditView(supplier, false);
		model.addAttribute(STR_SUPPLIER, supplier);
		model.addAttribute("mode", mode);
		return RESULT;
	}

	private void prepareSupplierForCreate(final Supplier supplier) {
		supplier.setPreviousName(null);
		if (Boolean.TRUE.equals(supplier.getSameAsCorrespondence())) {
			supplier.setPermAddressLine1(supplier.getCorrAddressLine1());
			supplier.setPermAddressLine2(supplier.getCorrAddressLine2());
			supplier.setPermCity(supplier.getCorrCity());
			supplier.setPermState(supplier.getCorrState());
			supplier.setPermPincode(supplier.getCorrPincode());
		}
		supplierService.populateLegacyAddresses(supplier);

		if (StringUtils.isNotBlank(supplier.getTinNumber())) {
			final String gst = supplier.getTinNumber().trim().toUpperCase();
			supplier.setTinNumber(gst);
			if (StringUtils.isBlank(supplier.getPanNumber()) && gst.length() >= 12) {
				supplier.setPanNumber(gst.substring(2, 12));
			}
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
		if (!isBlacklistedOrDebarred(supplier.getStatus())) {
			supplier.setBlacklistReason(null);
			supplier.setOrderReference(null);
		}
	}

	private void validateSupplierCreate(final Supplier supplier, final BindingResult errors) {
		final SupplierTypeEnum type = supplier.getSupplierType();
		if (type == null) {
			errors.rejectValue("supplierType", "supplier.type.required", "Entity Type is mandatory");
		} else if (type == SupplierTypeEnum.INDIVIDUALS) {
			supplier.setRegistrationNumber(null);
			supplier.setWebsiteUrl(null);
		} else if (type == SupplierTypeEnum.FIRM) {
			supplier.setWebsiteUrl(null);
			if (StringUtils.isBlank(supplier.getRegistrationNumber())) {
				errors.rejectValue("registrationNumber", "supplier.registrationNo.required",
						"Registration No is mandatory for Firm");
			}
		} else if (type == SupplierTypeEnum.COMPANY) {
			if (StringUtils.isBlank(supplier.getRegistrationNumber())) {
				errors.rejectValue("registrationNumber", "supplier.cin.required", "CIN is mandatory for Company");
			} else if (!supplier.getRegistrationNumber().matches(FinancialConstants.CIN_REGEX)) {
				errors.rejectValue("registrationNumber", "supplier.cin.invalid",
						"Enter valid 21-character CIN (e.g. U45200MH2010PTC012345)");
			}
		} else if (type == SupplierTypeEnum.LLP) {
			if (StringUtils.isBlank(supplier.getRegistrationNumber())) {
				errors.rejectValue("registrationNumber", "supplier.llpin.required", "LLPIN is mandatory for LLP");
			} else if (!supplier.getRegistrationNumber().matches(FinancialConstants.LLPIN_REGEX)) {
				errors.rejectValue("registrationNumber", "supplier.llpin.invalid",
						"Enter valid LLPIN (e.g. AAB-1234)");
			}
		}

		if (Boolean.TRUE.equals(supplier.getMsme()) && StringUtils.isBlank(supplier.getUrnNumber())) {
			errors.rejectValue("urnNumber", "supplier.urn.required", "Enter URN is mandatory when MSME is Yes");
		}

		if (isBlacklistedOrDebarred(supplier.getStatus())) {
			if (StringUtils.isBlank(supplier.getBlacklistReason())) {
				errors.rejectValue("blacklistReason", "supplier.blacklistReason.required",
						"Blacklist Reason is mandatory when status is Blacklisted or Debarred");
			}
			if (StringUtils.isBlank(supplier.getOrderReference())) {
				errors.rejectValue("orderReference", "supplier.orderReference.required",
						"Order Reference is mandatory when status is Blacklisted or Debarred");
			}
		}

		if (StringUtils.isNotBlank(supplier.getWebsiteUrl())
				&& !supplier.getWebsiteUrl().trim().matches(FinancialConstants.WEBSITE_URL_REGEX)) {
			errors.rejectValue("websiteUrl", "supplier.websiteUrl.invalid", "Enter valid Website URL");
		}

		if (StringUtils.isNotBlank(supplier.getFaxNumber())
				&& !supplier.getFaxNumber().trim().matches(FinancialConstants.FAX_REGEX)) {
			errors.rejectValue("faxNumber", "supplier.faxNumber.invalid", "Enter valid Fax Number");
		}

		if (StringUtils.isNotBlank(supplier.getMobileNumber())
				&& !supplier.getMobileNumber().trim().matches(FinancialConstants.MOBILE_IN_REGEX)) {
			errors.rejectValue("mobileNumber", "supplier.mobileNumber.invalid",
					"Mobile Number must be 10 digits starting with 6-9");
		}

		validateAddressBlock(supplier.getCorrAddressLine1(), supplier.getCorrCity(), supplier.getCorrState(),
				supplier.getCorrPincode(), "corr", errors);
		validateAddressBlock(supplier.getPermAddressLine1(), supplier.getPermCity(), supplier.getPermState(),
				supplier.getPermPincode(), "perm", errors);

		if (StringUtils.isNotBlank(supplier.getTinNumber()) && !"NIL".equalsIgnoreCase(supplier.getTinNumber())) {
			if (!supplier.getTinNumber().matches(GSTIN_REGEX)) {
				errors.rejectValue("tinNumber", "supplier.tinNumber.invalid",
						"Enter valid 15-character GSTIN (e.g. 27AABCU9603R1ZN)");
			} else {
				final GstVerificationResult gstResult = requesterServicedxVerification.verifyGstin(supplier.getTinNumber(), null);
				if (gstResult.isServiceAvailable()) {
					if (!gstResult.isVerified()) {
						errors.rejectValue("tinNumber", "supplier.tinNumber.verification.failed",
								StringUtils.defaultIfBlank(gstResult.getErrorMessage(), "GSTIN verification failed"));
					} else {
						if (StringUtils.isNotBlank(gstResult.getState())) {
							supplier.setGstRegisteredState(gstResult.getState());
						}
						if (StringUtils.isBlank(supplier.getPanNumber()) && StringUtils.isNotBlank(gstResult.getPan())) {
							supplier.setPanNumber(gstResult.getPan());
						}
					}
				}
			}
		}

		if (StringUtils.isNotBlank(supplier.getPanNumber())) {
			if (!supplier.getPanNumber().matches(Constants.PANNUMBER)) {
				errors.rejectValue("panNumber", "supplier.panNo.invalid",
						"Enter PAN No in correct format - XXXXX1234X");
			} else if (StringUtils.isNotBlank(supplier.getTinNumber()) && supplier.getTinNumber().length() == 15
					&& !supplier.getPanNumber().equals(supplier.getTinNumber().substring(2, 12))) {
				errors.rejectValue("panNumber", "supplier.panNo.gst.mismatch",
						"PAN No must match characters 3-12 of GSTIN");
			} else {
				final PanVerificationResult panResult = requesterServicedxVerification.verifyPan(
						supplier.getPanNumber(), null, null);
				if (panResult.isServiceAvailable() && !panResult.isVerified()) {
					errors.rejectValue("panNumber", "supplier.panNo.verification.failed",
							StringUtils.defaultIfBlank(panResult.getErrorMessage(), "PAN verification failed"));
				}
			}
		}

		if (StringUtils.isNotBlank(supplier.getIfscCode())) {
			if (!supplier.getIfscCode().matches(FinancialConstants.IFSC_REGEX)) {
				errors.rejectValue("ifscCode", "supplier.ifscCode.invalid",
						"IFSC Code must be 11 characters (4 letters + 0 + 6 alphanumerics)");
			} else {
				final IfscLookupResult ifscResult = requesterServicedxVerification.lookupIfsc(supplier.getIfscCode(), null);
				if (ifscResult.isServiceAvailable() && !ifscResult.isVerified()) {
					errors.rejectValue("ifscCode", "supplier.ifscCode.verification.failed",
							StringUtils.defaultIfBlank(ifscResult.getErrorMessage(), "IFSC code not found"));
				}
			}
		}

		if (StringUtils.isNotBlank(supplier.getBankAccount())
				&& !supplier.getBankAccount().matches(FinancialConstants.BANK_ACCOUNT_REGEX)) {
			errors.rejectValue("bankAccount", "supplier.bankAccount.invalid",
					"Bank Account Number must be 9 to 18 digits");
		}
	}

	private void validateAddressBlock(final String line1, final String city, final String state, final String pincode,
			final String prefix, final BindingResult errors) {
		if (StringUtils.isBlank(line1)) {
			errors.rejectValue(prefix + "AddressLine1", "supplier.addressLine1.required",
					"Address Line 1 is mandatory");
		}
		if (StringUtils.isBlank(city)) {
			errors.rejectValue(prefix + "City", "supplier.city.required", "City / Town / Village is mandatory");
		}
		if (StringUtils.isBlank(state)) {
			errors.rejectValue(prefix + "State", "supplier.state.required", "State / UT is mandatory");
		}
		if (StringUtils.isBlank(pincode)) {
			errors.rejectValue(prefix + "Pincode", "supplier.pincode.required", "PIN Code is mandatory");
		} else if (!pincode.trim().matches(FinancialConstants.PINCODE_REGEX)) {
			errors.rejectValue(prefix + "Pincode", "supplier.pincode.invalid", "PIN Code must be 6 digits");
		}
	}

	private boolean isLegacySupplier(final Supplier supplier) {
		if (supplier == null || supplier.getId() == null) {
			return false;
		}
		return StringUtils.isBlank(supplier.getCorrAddressLine1())
				&& StringUtils.isBlank(supplier.getPermAddressLine1())
				&& (StringUtils.isNotBlank(supplier.getCorrespondenceAddress())
						|| StringUtils.isNotBlank(supplier.getPaymentAddress()));
	}

	private void prepareSupplierForEditView(final Supplier supplier, final boolean prepopulateLegacyAddress) {
		if (supplier == null) {
			return;
		}
		if (prepopulateLegacyAddress) {
			if (StringUtils.isBlank(supplier.getCorrAddressLine1())
					&& StringUtils.isNotBlank(supplier.getCorrespondenceAddress())
					&& !"null".equalsIgnoreCase(supplier.getCorrespondenceAddress().trim())) {
				supplier.setCorrAddressLine1(supplier.getCorrespondenceAddress().trim());
			}
			if (StringUtils.isBlank(supplier.getPermAddressLine1())
					&& StringUtils.isNotBlank(supplier.getPaymentAddress())
					&& !"null".equalsIgnoreCase(supplier.getPaymentAddress().trim())) {
				supplier.setPermAddressLine1(supplier.getPaymentAddress().trim());
			}
		}
		final String resolvedState = resolveGstStateName(supplier.getGstRegisteredState(), supplier.getTinNumber());
		if (StringUtils.isNotBlank(resolvedState)) {
			supplier.setGstRegisteredState(resolvedState);
		}
	}

	private String resolveGstStateName(final String gstRegisteredState, final String tinNumber) {
		if (StringUtils.isNotBlank(gstRegisteredState)) {
			return gstRegisteredState.trim().toUpperCase();
		}
		return gstRegisteredState;
	}

	private void prepareSupplierForUpdate(final Supplier supplier, final Supplier existing,
			final boolean isLegacyRecord) {
		if (existing != null) {
			supplier.setId(existing.getId());
			supplier.setCode(existing.getCode());
			supplier.setCreatedBy(existing.getCreatedBy());
			supplier.setCreatedDate(existing.getCreatedDate());
			final String existingName = StringUtils.trimToEmpty(existing.getName());
			final String newName = StringUtils.trimToEmpty(supplier.getName());
			if (!existingName.equals(newName)) {
				supplier.setPreviousName(existing.getName());
			} else {
				supplier.setPreviousName(existing.getPreviousName());
			}
			if (StringUtils.isBlank(supplier.getTinNumber())) {
				supplier.setTinNumber(existing.getTinNumber());
			}
			if (StringUtils.isBlank(supplier.getPanNumber())) {
				supplier.setPanNumber(existing.getPanNumber());
			}
			if (StringUtils.isBlank(supplier.getCorrespondenceAddress())) {
				supplier.setCorrespondenceAddress(existing.getCorrespondenceAddress());
			}
			if (StringUtils.isBlank(supplier.getPaymentAddress())) {
				supplier.setPaymentAddress(existing.getPaymentAddress());
			}
		}
		if (!isLegacyRecord) {
			prepareSupplierForCreate(supplier);
			return;
		}
		if (Boolean.TRUE.equals(supplier.getSameAsCorrespondence())) {
			supplier.setPermAddressLine1(supplier.getCorrAddressLine1());
			supplier.setPermAddressLine2(supplier.getCorrAddressLine2());
			supplier.setPermCity(supplier.getCorrCity());
			supplier.setPermState(supplier.getCorrState());
			supplier.setPermPincode(supplier.getCorrPincode());
		}
		supplierService.populateLegacyAddresses(supplier);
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
		if (!isBlacklistedOrDebarred(supplier.getStatus())) {
			supplier.setBlacklistReason(null);
			supplier.setOrderReference(null);
		}
	}

	private void validateSupplierUpdate(final Supplier supplier, final Supplier existing,
			final boolean isLegacyRecord, final BindingResult errors) {
		if (!isLegacyRecord) {
			validateSupplierCreate(supplier, errors);
			return;
		}
		if (StringUtils.isBlank(supplier.getName())) {
			errors.rejectValue("name", "supplier.name.required", "Name is mandatory");
		}
		if (StringUtils.isBlank(supplier.getCorrAddressLine1())
				&& StringUtils.isBlank(supplier.getCorrespondenceAddress())) {
			errors.rejectValue("corrAddressLine1", "supplier.addressLine1.required", "Address Line 1 is mandatory");
		}
		if (StringUtils.isNotBlank(supplier.getCorrPincode())
				&& !supplier.getCorrPincode().trim().matches(FinancialConstants.PINCODE_REGEX)) {
			errors.rejectValue("corrPincode", "supplier.pincode.invalid", "PIN Code must be 6 digits");
		}
		if (StringUtils.isNotBlank(supplier.getPermPincode())
				&& !supplier.getPermPincode().trim().matches(FinancialConstants.PINCODE_REGEX)) {
			errors.rejectValue("permPincode", "supplier.pincode.invalid", "PIN Code must be 6 digits");
		}
		if (StringUtils.isBlank(supplier.getContactPerson())) {
			errors.rejectValue("contactPerson", "supplier.contactPerson.required", "Contact Person is mandatory");
		}
		if (StringUtils.isBlank(supplier.getMobileNumber())) {
			errors.rejectValue("mobileNumber", "supplier.mobileNumber.required", "Mobile Number is mandatory");
		} else if (!supplier.getMobileNumber().trim().matches(FinancialConstants.MOBILE_IN_REGEX)) {
			errors.rejectValue("mobileNumber", "supplier.mobileNumber.invalid",
					"Mobile Number must be 10 digits starting with 6-9");
		}
		if (supplier.getStatus() == null) {
			errors.rejectValue("status", "supplier.status.required", "Status is mandatory");
		}
		if (isBlacklistedOrDebarred(supplier.getStatus())) {
			if (StringUtils.isBlank(supplier.getBlacklistReason())) {
				errors.rejectValue("blacklistReason", "supplier.blacklistReason.required",
						"Blacklist Reason is mandatory when status is Blacklisted or Debarred");
			}
			if (StringUtils.isBlank(supplier.getOrderReference())) {
				errors.rejectValue("orderReference", "supplier.orderReference.required",
						"Order Reference is mandatory when status is Blacklisted or Debarred");
			}
		}
		if (Boolean.TRUE.equals(supplier.getMsme()) && StringUtils.isBlank(supplier.getUrnNumber())) {
			errors.rejectValue("urnNumber", "supplier.urn.required", "Enter URN is mandatory when MSME is Yes");
		}
		if (StringUtils.isNotBlank(supplier.getFaxNumber())
				&& !supplier.getFaxNumber().trim().matches(FinancialConstants.FAX_REGEX)) {
			errors.rejectValue("faxNumber", "supplier.faxNumber.invalid", "Enter valid Fax Number");
		}
		if (StringUtils.isNotBlank(supplier.getWebsiteUrl())
				&& !supplier.getWebsiteUrl().trim().matches(FinancialConstants.WEBSITE_URL_REGEX)) {
			errors.rejectValue("websiteUrl", "supplier.websiteUrl.invalid", "Enter valid Website URL");
		}
		if (StringUtils.isNotBlank(supplier.getIfscCode())
				&& (existing == null
						|| !supplier.getIfscCode().equalsIgnoreCase(StringUtils.trimToEmpty(existing.getIfscCode())))
				&& !supplier.getIfscCode().matches(FinancialConstants.IFSC_REGEX)) {
			errors.rejectValue("ifscCode", "supplier.ifscCode.invalid",
					"IFSC Code must be 11 characters (4 letters + 0 + 6 alphanumerics)");
		}
		if (StringUtils.isNotBlank(supplier.getBankAccount())
				&& (existing == null
						|| !supplier.getBankAccount().equals(StringUtils.trimToEmpty(existing.getBankAccount())))
				&& !supplier.getBankAccount().matches(FinancialConstants.BANK_ACCOUNT_REGEX)) {
			errors.rejectValue("bankAccount", "supplier.bankAccount.invalid",
					"Bank Account Number must be 9 to 18 digits");
		}
	}

	private boolean isBlacklistedOrDebarred(final EgwStatus status) {
		if (status == null) {
			return false;
		}
		EgwStatus resolved = status;
		if (resolved.getCode() == null && resolved.getId() != null) {
			resolved = egwStatusHibDAO.findById(resolved.getId(), false);
		}
		if (resolved == null || resolved.getCode() == null) {
			return false;
		}
		final String code = resolved.getCode().trim();
		return "Blacklisted".equalsIgnoreCase(code) || "Debarred".equalsIgnoreCase(code)
				|| "Blacklisted/Debarred".equalsIgnoreCase(code);
	}

	private void bindValidationException(final ValidationException ex, final BindingResult errors) {
		if (ex.getErrors() == null) {
			return;
		}
		for (final ValidationError err : ex.getErrors()) {
			errors.rejectValue(err.getKey(), err.getKey(), err.getMessage());
		}
	}

}