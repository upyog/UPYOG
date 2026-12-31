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
package org.egov.egf.web.controller.contractor;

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
import org.egov.egf.masters.services.ContractorService;
import org.egov.egf.masters.services.RequesterServicedxVerification;
import org.egov.egf.masters.services.RequesterServicedxVerification.GstVerificationResult;
import org.egov.egf.masters.services.RequesterServicedxVerification.IfscLookupResult;
import org.egov.egf.masters.services.RequesterServicedxVerification.PanVerificationResult;
import org.egov.egf.web.adaptor.ContractorJsonAdaptor;
import org.egov.eis.web.contract.WorkflowContainer;
import org.egov.eis.web.controller.workflow.GenericWorkFlowController;
import org.egov.enums.ContractorTypeEnum;
import org.egov.enums.VendorApprovalStatus;
import org.egov.enums.VendorCreatedSource;
import org.egov.infra.validation.SanitizeHtml;
import org.egov.infra.validation.regex.Constants;
import org.egov.infra.workflow.entity.StateHistory;
import org.egov.model.masters.Contractor;
import org.egov.model.masters.ContractorSearchRequest;
import org.egov.utils.FinancialConstants;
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
@RequestMapping(value = "/contractor")
public class CreateContractorController extends GenericWorkFlowController {

	private static final String STR_CONTRACTOR = "contractor";
	private static final String STR_CONTRACTOR_SEARCH_REQUEST = "contractorSearchRequest";
	private static final String NEW = "contractor-new";
	private static final String RESULT = "contractor-result";
	private static final String EDIT = "contractor-edit";
	private static final String VIEW = "contractor-view";
	private static final String INBOX = "contractor-inbox";
	private static final String SEARCH = "contractor-search";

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
	private ContractorService contractorService;

	@Autowired
	private RequesterServicedxVerification requesterServicedxVerification;

	@Autowired
	private MessageSource messageSource;

	@InitBinder
	public void initBinder(WebDataBinder binder) {
		binder.setDisallowedFields("id");
	}

	private void prepareNewForm(final Model model) {
		model.addAttribute("banks", createBankService.getByIsActiveTrueOrderByName());
		final List<EgwStatus> allStatuses = egwStatusHibDAO
				.getStatusByModule(FinancialConstants.STATUS_MODULE_NAME_CONTRACTOR);
		final List<EgwStatus> selectableStatuses = new ArrayList<>();
		if (allStatuses != null) {
			for (final EgwStatus st : allStatuses) {
				if (st != null && !"Pending Approval".equalsIgnoreCase(st.getCode())) {
					selectableStatuses.add(st);
				}
			}
		}
		model.addAttribute("statuses", selectableStatuses);
		model.addAttribute("states", STATES_UT_LIST);
	}

	/**
	 * Populates workflow matrix attributes, state history, and {@code currentState} for Contractor forms.
	 * Passes {@code null} when the prior workflow has completed ({@code END}) so modifications start
	 * a fresh matrix lookup for approver designations.
	 *
	 * @param model Spring MVC model
	 * @param contractor contractor entity whose workflow state is being prepared
	 */
	private void prepareContractorWorkflow(final Model model, final Contractor contractor) {
		final WorkflowContainer container = new WorkflowContainer();
		prepareWorkflow(model, contractor, container);
		model.addAttribute("stateType", contractor.getClass().getSimpleName());
		model.addAttribute("currentState",
				contractor.getCurrentState() != null && !contractor.transitionCompleted()
						? contractor.getCurrentState().getValue()
						: null);
		if (contractor.getState() != null) {
			final List<StateHistory> history = contractor.getStateHistory();
			model.addAttribute("workflowHistory", history);
		}
	}

	@PostMapping(value = "/newform")
	public String showNewForm(@ModelAttribute(STR_CONTRACTOR) final Contractor contractor, final Model model) {
		prepareNewForm(model);
		final Contractor newContractor = new Contractor();
		newContractor.setContractorType(ContractorTypeEnum.FIRM);
		prepareContractorWorkflow(model, newContractor);
		model.addAttribute(STR_CONTRACTOR, newContractor);
		return NEW;
	}

	@PostMapping(value = "/create")
	public String create(@Valid @ModelAttribute final Contractor contractor, final BindingResult errors,
			@RequestParam(value = "approvalPosition", required = false) final Long approvalPosition,
			@RequestParam(value = "approvalComent", required = false) final String approvalComent,
			@RequestParam(value = "workFlowAction", required = false) final String workFlowAction,
			final Model model, final RedirectAttributes redirectAttrs) throws IOException {

		prepareContractorForCreate(contractor);
		contractor.setCreatedSource(VendorCreatedSource.FINANCE.name());
		validateContractorCreate(contractor, errors);

		if (errors.hasErrors()) {
			prepareNewForm(model);
			prepareContractorWorkflow(model, contractor);
			return NEW;
		}
		if (approvalPosition == null) {
			errors.reject("workflow.approver.required", "Approver is mandatory to forward for approval");
			prepareNewForm(model);
			prepareContractorWorkflow(model, contractor);
			return NEW;
		}
		final String action = StringUtils.isNotBlank(workFlowAction)
				? workFlowAction
				: FinancialConstants.BUTTONFORWARD;
		contractorService.createWithWorkflow(contractor, approvalPosition, approvalComent, action);
		redirectAttrs.addFlashAttribute("message", "Contractor created and forwarded for approval");

		return "redirect:/contractor/result/" + contractor.getId() + "/create";
	}

	private void prepareContractorForCreate(final Contractor contractor) {
		if (Boolean.TRUE.equals(contractor.getSameAsCorrespondence())) {
			contractor.setPermAddressLine1(contractor.getCorrAddressLine1());
			contractor.setPermAddressLine2(contractor.getCorrAddressLine2());
			contractor.setPermCity(contractor.getCorrCity());
			contractor.setPermState(contractor.getCorrState());
			contractor.setPermPincode(contractor.getCorrPincode());
		}
		contractorService.populateLegacyAddresses(contractor);

		if (StringUtils.isNotBlank(contractor.getTinNumber())) {
			final String gst = contractor.getTinNumber().trim().toUpperCase();
			contractor.setTinNumber(gst);
			if (StringUtils.isBlank(contractor.getPanNumber()) && gst.length() >= 12) {
				contractor.setPanNumber(gst.substring(2, 12));
			}
		}
		if (StringUtils.isNotBlank(contractor.getPanNumber())) {
			contractor.setPanNumber(contractor.getPanNumber().trim().toUpperCase());
		}
		if (StringUtils.isNotBlank(contractor.getGstRegisteredState())) {
			contractor.setGstRegisteredState(contractor.getGstRegisteredState().trim().toUpperCase());
		}
		if (StringUtils.isNotBlank(contractor.getIfscCode())) {
			contractor.setIfscCode(contractor.getIfscCode().trim().toUpperCase());
		}
		if (StringUtils.isNotBlank(contractor.getRegistrationNumber())) {
			contractor.setRegistrationNumber(contractor.getRegistrationNumber().trim().toUpperCase());
		}
		if (!Boolean.TRUE.equals(contractor.getMsme())) {
			contractor.setUrnNumber(null);
		} else if (StringUtils.isNotBlank(contractor.getUrnNumber())) {
			contractor.setUrnNumber(contractor.getUrnNumber().trim().toUpperCase());
		}
		if (!isBlacklistedOrDebarred(contractor.getStatus())) {
			contractor.setBlacklistReason(null);
			contractor.setOrderReference(null);
		}
	}

	private void validateContractorCreate(final Contractor contractor, final BindingResult errors) {
		final ContractorTypeEnum type = contractor.getContractorType();
		if (type == null) {
			errors.rejectValue("contractorType", "contractor.type.required", "Entity Type is mandatory");
		} else if (type == ContractorTypeEnum.INDIVIDUALS) {
			contractor.setRegistrationNumber(null);
			contractor.setWebsiteUrl(null);
		} else if (type == ContractorTypeEnum.FIRM) {
			contractor.setWebsiteUrl(null);
			if (StringUtils.isBlank(contractor.getRegistrationNumber())) {
				errors.rejectValue("registrationNumber", "contractor.registrationNo.required",
						"Registration No is mandatory for Firm");
			}
		} else if (type == ContractorTypeEnum.COMPANY) {
			if (StringUtils.isBlank(contractor.getRegistrationNumber())) {
				errors.rejectValue("registrationNumber", "contractor.cin.required", "CIN is mandatory for Company");
			} else if (!contractor.getRegistrationNumber().matches(FinancialConstants.CIN_REGEX)) {
				errors.rejectValue("registrationNumber", "contractor.cin.invalid",
						"Enter valid 21-character CIN (e.g. U45200MH2010PTC012345)");
			}
		} else if (type == ContractorTypeEnum.LLP) {
			if (StringUtils.isBlank(contractor.getRegistrationNumber())) {
				errors.rejectValue("registrationNumber", "contractor.llpin.required", "LLPIN is mandatory for LLP");
			} else if (!contractor.getRegistrationNumber().matches(FinancialConstants.LLPIN_REGEX)) {
				errors.rejectValue("registrationNumber", "contractor.llpin.invalid",
						"Enter valid LLPIN (e.g. AAB-1234)");
			}
		}

		if (Boolean.TRUE.equals(contractor.getMsme()) && StringUtils.isBlank(contractor.getUrnNumber())) {
			errors.rejectValue("urnNumber", "contractor.urn.required", "Enter URN is mandatory when MSME is Yes");
		}
		if (isBlacklistedOrDebarred(contractor.getStatus())) {
			if (StringUtils.isBlank(contractor.getBlacklistReason())) {
				errors.rejectValue("blacklistReason", "contractor.blacklistReason.required",
						"Blacklist Reason is mandatory when status is Blacklisted or Debarred");
			}
			if (StringUtils.isBlank(contractor.getOrderReference())) {
				errors.rejectValue("orderReference", "contractor.orderReference.required",
						"Order Reference is mandatory when status is Blacklisted or Debarred");
			}
		}

		if (StringUtils.isNotBlank(contractor.getWebsiteUrl())
				&& !contractor.getWebsiteUrl().trim().matches(FinancialConstants.WEBSITE_URL_REGEX)) {
			errors.rejectValue("websiteUrl", "contractor.websiteUrl.invalid", "Enter valid Website URL");
		}

		if (StringUtils.isNotBlank(contractor.getFaxNumber())
				&& !contractor.getFaxNumber().trim().matches(FinancialConstants.FAX_REGEX)) {
			errors.rejectValue("faxNumber", "contractor.faxNumber.invalid", "Enter valid Fax Number");
		}

		if (StringUtils.isNotBlank(contractor.getMobileNumber())
				&& !contractor.getMobileNumber().trim().matches(FinancialConstants.MOBILE_IN_REGEX)) {
			errors.rejectValue("mobileNumber", "contractor.mobileNumber.invalid",
					"Mobile Number must be 10 digits starting with 6-9");
		}

		validateAddressBlock(contractor.getCorrAddressLine1(), contractor.getCorrCity(), contractor.getCorrState(),
				contractor.getCorrPincode(), "corr", errors);
		validateAddressBlock(contractor.getPermAddressLine1(), contractor.getPermCity(), contractor.getPermState(),
				contractor.getPermPincode(), "perm", errors);

		if (StringUtils.isNotBlank(contractor.getTinNumber()) && !"NIL".equalsIgnoreCase(contractor.getTinNumber())) {
			final GstVerificationResult gstResult = requesterServicedxVerification.verifyGstin(contractor.getTinNumber(), null);
			if (gstResult.isServiceAvailable()) {
				if (!gstResult.isVerified()) {
					errors.rejectValue("tinNumber", "contractor.tinNumber.verification.failed",
							StringUtils.defaultIfBlank(gstResult.getErrorMessage(), "GSTIN verification failed"));
				} else {
					if (StringUtils.isNotBlank(gstResult.getState())) {
						contractor.setGstRegisteredState(gstResult.getState());
					}
					if (StringUtils.isBlank(contractor.getPanNumber()) && StringUtils.isNotBlank(gstResult.getPan())) {
						contractor.setPanNumber(gstResult.getPan());
					}
				}
			}
		}

		if (StringUtils.isBlank(contractor.getPanNumber())) {
			errors.rejectValue("panNumber", "contractor.panNo.required", "PAN No is mandatory");
		} else if (!contractor.getPanNumber().matches(Constants.PANNUMBER)) {
			errors.rejectValue("panNumber", "contractor.panNo.invalid",
					"Enter PAN No in correct format - XXXXX1234X");
		} else if (StringUtils.isNotBlank(contractor.getTinNumber()) && contractor.getTinNumber().length() == 15
				&& !contractor.getPanNumber().equals(contractor.getTinNumber().substring(2, 12))) {
			errors.rejectValue("panNumber", "contractor.panNo.gst.mismatch",
					"PAN No must match characters 3-12 of GST/TIN No");
		} else {
			final PanVerificationResult panResult = requesterServicedxVerification.verifyPan(
					contractor.getPanNumber(), null, null);
			if (panResult.isServiceAvailable() && !panResult.isVerified()) {
				errors.rejectValue("panNumber", "contractor.panNo.verification.failed",
						StringUtils.defaultIfBlank(panResult.getErrorMessage(), "PAN verification failed"));
			}
		}

		if (StringUtils.isBlank(contractor.getIfscCode())) {
			errors.rejectValue("ifscCode", "contractor.ifscCode.required", "IFSC Code is mandatory");
		} else if (!contractor.getIfscCode().matches(FinancialConstants.IFSC_REGEX)) {
			errors.rejectValue("ifscCode", "contractor.ifscCode.invalid",
					"IFSC Code must be 11 characters (4 letters + 0 + 6 alphanumerics)");
		} else {
			final IfscLookupResult ifscResult = requesterServicedxVerification.lookupIfsc(contractor.getIfscCode(), null);
			if (ifscResult.isServiceAvailable() && !ifscResult.isVerified()) {
				errors.rejectValue("ifscCode", "contractor.ifscCode.verification.failed",
						StringUtils.defaultIfBlank(ifscResult.getErrorMessage(), "IFSC code not found"));
			}
		}

		if (StringUtils.isBlank(contractor.getBankAccount())) {
			errors.rejectValue("bankAccount", "contractor.bankAccount.required", "Bank Account Number is mandatory");
		} else if (!contractor.getBankAccount().matches(FinancialConstants.BANK_ACCOUNT_REGEX)) {
			errors.rejectValue("bankAccount", "contractor.bankAccount.invalid",
					"Bank Account Number must be 9 to 18 digits");
		}
	}

	private void validateAddressBlock(final String line1, final String city, final String state, final String pincode,
			final String prefix, final BindingResult errors) {
		if (StringUtils.isBlank(line1)) {
			errors.rejectValue(prefix + "AddressLine1", "contractor.addressLine1.required",
					"Address Line 1 is mandatory");
		}
		if (StringUtils.isBlank(city)) {
			errors.rejectValue(prefix + "City", "contractor.city.required", "City / Town / Village is mandatory");
		}
		if (StringUtils.isBlank(state)) {
			errors.rejectValue(prefix + "State", "contractor.state.required", "State / UT is mandatory");
		}
		if (StringUtils.isBlank(pincode)) {
			errors.rejectValue(prefix + "Pincode", "contractor.pincode.required", "PIN Code is mandatory");
		} else if (!pincode.trim().matches(FinancialConstants.PINCODE_REGEX)) {
			errors.rejectValue(prefix + "Pincode", "contractor.pincode.invalid", "PIN Code must be 6 digits");
		}
	}

	/**
	 * Opens the Contractor Modify screen, blocking edits while {@code PENDING_CREATE} or {@code PENDING_UPDATE}
	 * and prefilling {@code previousName} with the current contractor name.
	 *
	 * @param id contractor primary key
	 * @param model Spring MVC model
	 * @param redirectAttrs flash attributes used when redirecting pending records to View
	 * @return {@code contractor-edit} view name, or redirect to read-only View if pending approval
	 */
	@GetMapping(value = "/edit/{id}")
	public String edit(@PathVariable("id") final Long id, final Model model, final RedirectAttributes redirectAttrs) {
		final Contractor contractor = contractorService.getById(id);
		if (contractor != null && isPendingApproval(contractor.getApprovalStatus())) {
			redirectAttrs.addFlashAttribute("warningMessage", getPendingApprovalMessage(contractor.getApprovalStatus()));
			return "redirect:/contractor/result/" + contractor.getId() + "/view";
		}
		final boolean isLegacyRecord = isLegacyContractor(contractor);
		prepareContractorForEditView(contractor, true);
		if (contractor != null) {
			contractor.setPreviousName(contractor.getName());
		}
		prepareNewForm(model);
		prepareContractorWorkflow(model, contractor);
		model.addAttribute("isLegacyRecord", isLegacyRecord);
		model.addAttribute(STR_CONTRACTOR, contractor);
		return EDIT;
	}

	@PostMapping(value = { "/update", "/update/{id}" })
	public String update(@PathVariable(value = "id", required = false) final Long pathId,
			@Valid @ModelAttribute final Contractor contractor, final BindingResult errors,
			@RequestParam(value = "approvalPosition", required = false) final Long approvalPosition,
			@RequestParam(value = "approvalComent", required = false) final String approvalComent,
			@RequestParam(value = "workFlowAction", required = false) final String workFlowAction,
			final Model model, final RedirectAttributes redirectAttrs) {
		final Long resolvedId = pathId != null ? pathId : contractor.getId();
		if (resolvedId != null) {
			contractor.setId(resolvedId);
		}
		final Contractor existing = resolvedId != null ? contractorService.getById(resolvedId) : null;
		if (existing != null && isPendingApproval(existing.getApprovalStatus())) {
			redirectAttrs.addFlashAttribute("warningMessage", getPendingApprovalMessage(existing.getApprovalStatus()));
			return "redirect:/contractor/result/" + existing.getId() + "/view";
		}
		final boolean isLegacyRecord = isLegacyContractor(existing);
		prepareContractorForUpdate(contractor, existing, isLegacyRecord);
		validateContractorUpdate(contractor, existing, isLegacyRecord, errors);
		if (errors.hasErrors()) {
			prepareNewForm(model);
			prepareContractorWorkflow(model, existing != null ? existing : contractor);
			model.addAttribute("isLegacyRecord", isLegacyRecord);
			return EDIT;
		}
		if (existing == null) {
			errors.reject("contractor.not.found", "Contractor record not found");
			prepareNewForm(model);
			model.addAttribute("isLegacyRecord", false);
			return EDIT;
		}
		if (approvalPosition == null) {
			errors.reject("workflow.approver.required", "Approver is mandatory to forward for approval");
			prepareNewForm(model);
			prepareContractorWorkflow(model, existing);
			model.addAttribute("isLegacyRecord", isLegacyRecord);
			return EDIT;
		}
		final String action = StringUtils.isNotBlank(workFlowAction)
				? workFlowAction
				: FinancialConstants.BUTTONFORWARD;
		contractorService.submitUpdateForApproval(existing, contractor, approvalPosition, approvalComent, action);
		redirectAttrs.addFlashAttribute("message", "Contractor modification forwarded for approval");
		return "redirect:/contractor/result/" + existing.getId() + "/view";
	}

	/**
	 * Displays the Finance Inbox approval screen for a pending Contractor create or modification request.
	 * For {@code PENDING_UPDATE}, deserializes {@code pending_payload} into {@code proposedContractor}
	 * so approvers review the proposed changes before approving.
	 *
	 * @param id contractor primary key
	 * @param model Spring MVC model
	 * @return {@code contractor-inbox} view name
	 */
	@GetMapping(value = "/inbox/{id}")
	public String inbox(@PathVariable("id") final Long id, final Model model) {
		final Contractor contractor = contractorService.getById(id);
		if (contractor == null) {
			return SEARCH;
		}
		if (VendorApprovalStatus.REJECTED.name().equalsIgnoreCase(contractor.getApprovalStatus())) {
			final Contractor editable = StringUtils.isNotBlank(contractor.getPendingPayload())
					? contractorService.deserializePendingPayload(contractor.getPendingPayload())
					: contractor;
			if (editable != contractor) {
				editable.setId(contractor.getId());
				editable.setCode(contractor.getCode());
				editable.setApprovalStatus(contractor.getApprovalStatus());
			}
			final boolean isLegacyRecord = isLegacyContractor(contractor);
			prepareContractorForEditView(editable, true);
			prepareNewForm(model);
			prepareContractorWorkflow(model, contractor);
			model.addAttribute("isLegacyRecord", isLegacyRecord);
			model.addAttribute(STR_CONTRACTOR, editable);
			return EDIT;
		}
		prepareContractorForEditView(contractor, false);
		prepareNewForm(model);
		prepareContractorWorkflow(model, contractor);
		if (VendorApprovalStatus.PENDING_UPDATE.name().equalsIgnoreCase(contractor.getApprovalStatus())
				&& StringUtils.isNotBlank(contractor.getPendingPayload())) {
			final Contractor proposed = contractorService.deserializePendingPayload(contractor.getPendingPayload());
			if (proposed != null) {
				proposed.setCode(contractor.getCode());
				prepareContractorForEditView(proposed, false);
			}
			model.addAttribute("proposedContractor", proposed);
		}
		model.addAttribute(STR_CONTRACTOR, contractor);
		return INBOX;
	}

	/**
	 * Processes approval actions submitted from the Contractor Inbox screen.
	 * Reject flow is currently guarded/disabled until formally enabled.
	 *
	 * @param id contractor primary key
	 * @param contractor bound form model
	 * @param approvalPosition optional next approver HRMS position ID
	 * @param approvalComent approver remarks
	 * @param workFlowAction submitted workflow action (e.g., {@code Approve})
	 * @param redirectAttrs flash attributes for status banners
	 * @return redirect to the Contractor result/view page (or back to inbox if rejected while disabled)
	 */
	@PostMapping(value = "/inbox/{id}")
	public String processInbox(@PathVariable("id") final Long id,
			@ModelAttribute(STR_CONTRACTOR) final Contractor contractor,
			final BindingResult errors,
			@RequestParam(value = "approvalPosition", required = false) final Long approvalPosition,
			@RequestParam(value = "approvalComent", required = false) final String approvalComent,
			@RequestParam(value = "workFlowAction", required = false) final String workFlowAction,
			final Model model,
			final RedirectAttributes redirectAttrs) {
		if (FinancialConstants.BUTTONREJECT.equalsIgnoreCase(workFlowAction)) {
			redirectAttrs.addFlashAttribute("warningMessage", "Reject flow is currently disabled. Only Approve is allowed.");
			return "redirect:/contractor/inbox/" + id;
		}
		if (FinancialConstants.BUTTONFORWARD.equalsIgnoreCase(workFlowAction)) {
			final Contractor existing = contractorService.getById(id);
			if (existing == null) {
				return SEARCH;
			}
			final boolean isLegacyRecord = isLegacyContractor(existing);
			contractor.setId(existing.getId());
			prepareContractorForUpdate(contractor, existing, isLegacyRecord);
			validateContractorUpdate(contractor, existing, isLegacyRecord, errors);
			if (errors.hasErrors()) {
				prepareNewForm(model);
				prepareContractorWorkflow(model, existing);
				model.addAttribute("isLegacyRecord", isLegacyRecord);
				return EDIT;
			}
		}
		final Contractor updated = contractorService.processWorkflowAction(
				id, contractor, approvalPosition, approvalComent, workFlowAction);
		if (FinancialConstants.BUTTONAPPROVE.equalsIgnoreCase(workFlowAction)) {
			redirectAttrs.addFlashAttribute("message", "Contractor approved successfully");
		} else if (FinancialConstants.BUTTONREJECT.equalsIgnoreCase(workFlowAction)) {
			redirectAttrs.addFlashAttribute("message", "Contractor rejected and sent back to initiator");
		} else if (FinancialConstants.BUTTONCANCEL.equalsIgnoreCase(workFlowAction)) {
			redirectAttrs.addFlashAttribute("message", "Contractor workflow cancelled");
		} else {
			redirectAttrs.addFlashAttribute("message", "Contractor forwarded for approval");
		}
		return "redirect:/contractor/result/" + (updated != null ? updated.getId() : id) + "/view";
	}

	private boolean isPendingApproval(final String approvalStatus) {
		return VendorApprovalStatus.isPending(approvalStatus);
	}

	private String getPendingApprovalMessage(final String approvalStatus) {
		if (VendorApprovalStatus.PENDING_UPDATE.name().equalsIgnoreCase(approvalStatus)) {
			return "This contractor has a modification request Pending Approval and cannot be modified until it is approved.";
		}
		return "This contractor is currently Pending Approval and cannot be modified until it is approved.";
	}

	private boolean isLegacyContractor(final Contractor contractor) {
		if (contractor == null || contractor.getId() == null) {
			return false;
		}
		return StringUtils.isBlank(contractor.getCorrAddressLine1())
				&& StringUtils.isBlank(contractor.getPermAddressLine1())
				&& (StringUtils.isNotBlank(contractor.getCorrespondenceAddress())
						|| StringUtils.isNotBlank(contractor.getPaymentAddress()));
	}

	private void prepareContractorForEditView(final Contractor contractor, final boolean prepopulateLegacyAddress) {
		if (contractor == null) {
			return;
		}
		if (prepopulateLegacyAddress) {
			if (StringUtils.isBlank(contractor.getCorrAddressLine1())
					&& StringUtils.isNotBlank(contractor.getCorrespondenceAddress())
					&& !"null".equalsIgnoreCase(contractor.getCorrespondenceAddress().trim())) {
				contractor.setCorrAddressLine1(contractor.getCorrespondenceAddress().trim());
			}
			if (StringUtils.isBlank(contractor.getPermAddressLine1())
					&& StringUtils.isNotBlank(contractor.getPaymentAddress())
					&& !"null".equalsIgnoreCase(contractor.getPaymentAddress().trim())) {
				contractor.setPermAddressLine1(contractor.getPaymentAddress().trim());
			}
		}
		final String resolvedState = resolveGstStateName(contractor.getGstRegisteredState(), contractor.getTinNumber());
		if (StringUtils.isNotBlank(resolvedState)) {
			contractor.setGstRegisteredState(resolvedState);
		}
	}

	private String resolveGstStateName(final String gstRegisteredState, final String tinNumber) {
		if (StringUtils.isNotBlank(gstRegisteredState)) {
			return gstRegisteredState.trim().toUpperCase();
		}
		return gstRegisteredState;
	}

	private void prepareContractorForUpdate(final Contractor contractor, final Contractor existing,
			final boolean isLegacyRecord) {
		if (existing != null) {
			// Preserve immutable columns
			contractor.setCode(existing.getCode());
			final String existingName = StringUtils.trimToEmpty(existing.getName());
			final String newName = StringUtils.trimToEmpty(contractor.getName());
			if (!existingName.equals(newName)) {
				contractor.setPreviousName(existing.getName());
			} else {
				contractor.setPreviousName(existing.getPreviousName());
			}
			if (StringUtils.isBlank(contractor.getTinNumber())) {
				contractor.setTinNumber(existing.getTinNumber());
			}
			if (StringUtils.isBlank(contractor.getPanNumber())) {
				contractor.setPanNumber(existing.getPanNumber());
			}
		}
		if (!isLegacyRecord) {
			prepareContractorForCreate(contractor);
			return;
		}
		if (Boolean.TRUE.equals(contractor.getSameAsCorrespondence())) {
			contractor.setPermAddressLine1(contractor.getCorrAddressLine1());
			contractor.setPermAddressLine2(contractor.getCorrAddressLine2());
			contractor.setPermCity(contractor.getCorrCity());
			contractor.setPermState(contractor.getCorrState());
			contractor.setPermPincode(contractor.getCorrPincode());
		}
		contractorService.populateLegacyAddresses(contractor);
		if (StringUtils.isNotBlank(contractor.getTinNumber())) {
			contractor.setTinNumber(contractor.getTinNumber().trim().toUpperCase());
		}
		if (StringUtils.isNotBlank(contractor.getPanNumber())) {
			contractor.setPanNumber(contractor.getPanNumber().trim().toUpperCase());
		}
		if (StringUtils.isNotBlank(contractor.getGstRegisteredState())) {
			contractor.setGstRegisteredState(contractor.getGstRegisteredState().trim().toUpperCase());
		}
		if (StringUtils.isNotBlank(contractor.getIfscCode())) {
			contractor.setIfscCode(contractor.getIfscCode().trim().toUpperCase());
		}
		if (StringUtils.isNotBlank(contractor.getRegistrationNumber())) {
			contractor.setRegistrationNumber(contractor.getRegistrationNumber().trim().toUpperCase());
		}
		if (!Boolean.TRUE.equals(contractor.getMsme())) {
			contractor.setUrnNumber(null);
		} else if (StringUtils.isNotBlank(contractor.getUrnNumber())) {
			contractor.setUrnNumber(contractor.getUrnNumber().trim().toUpperCase());
		}
		if (!isBlacklistedOrDebarred(contractor.getStatus())) {
			contractor.setBlacklistReason(null);
			contractor.setOrderReference(null);
		}
	}

	private void validateContractorUpdate(final Contractor contractor, final Contractor existing,
			final boolean isLegacyRecord, final BindingResult errors) {
		if (!isLegacyRecord) {
			validateContractorCreate(contractor, errors);
			return;
		}
		if (StringUtils.isBlank(contractor.getName())) {
			errors.rejectValue("name", "contractor.name.required", "Name is mandatory");
		}
		if (StringUtils.isBlank(contractor.getCorrAddressLine1())
				&& StringUtils.isBlank(contractor.getCorrespondenceAddress())) {
			errors.rejectValue("corrAddressLine1", "contractor.addressLine1.required",
					"Address Line 1 is mandatory");
		}
		if (StringUtils.isNotBlank(contractor.getCorrPincode())
				&& !contractor.getCorrPincode().trim().matches(FinancialConstants.PINCODE_REGEX)) {
			errors.rejectValue("corrPincode", "contractor.pincode.invalid", "PIN Code must be 6 digits");
		}
		if (StringUtils.isNotBlank(contractor.getPermPincode())
				&& !contractor.getPermPincode().trim().matches(FinancialConstants.PINCODE_REGEX)) {
			errors.rejectValue("permPincode", "contractor.pincode.invalid", "PIN Code must be 6 digits");
		}
		if (StringUtils.isBlank(contractor.getContactPerson())) {
			errors.rejectValue("contactPerson", "contractor.contactPerson.required", "Contact Person is mandatory");
		}
		if (StringUtils.isBlank(contractor.getMobileNumber())) {
			errors.rejectValue("mobileNumber", "contractor.mobileNumber.required", "Mobile Number is mandatory");
		} else if (!contractor.getMobileNumber().trim().matches(FinancialConstants.MOBILE_IN_REGEX)) {
			errors.rejectValue("mobileNumber", "contractor.mobileNumber.invalid",
					"Mobile Number must be 10 digits starting with 6-9");
		}
		if (contractor.getStatus() == null) {
			errors.rejectValue("status", "contractor.status.required", "Status is mandatory");
		}
		if (Boolean.TRUE.equals(contractor.getMsme()) && StringUtils.isBlank(contractor.getUrnNumber())) {
			errors.rejectValue("urnNumber", "contractor.urn.required", "Enter URN is mandatory when MSME is Yes");
		}
		if (isBlacklistedOrDebarred(contractor.getStatus())) {
			if (StringUtils.isBlank(contractor.getBlacklistReason())) {
				errors.rejectValue("blacklistReason", "contractor.blacklistReason.required",
						"Blacklist Reason is mandatory when status is Blacklisted or Debarred");
			}
			if (StringUtils.isBlank(contractor.getOrderReference())) {
				errors.rejectValue("orderReference", "contractor.orderReference.required",
						"Order Reference is mandatory when status is Blacklisted or Debarred");
			}
		}
		if (StringUtils.isNotBlank(contractor.getFaxNumber())
				&& !contractor.getFaxNumber().trim().matches(FinancialConstants.FAX_REGEX)) {
			errors.rejectValue("faxNumber", "contractor.faxNumber.invalid", "Enter valid Fax Number");
		}
		if (Boolean.TRUE.equals(contractor.getMsme()) && StringUtils.isBlank(contractor.getUrnNumber())) {
			errors.rejectValue("urnNumber", "contractor.urn.required", "Enter URN is mandatory when MSME is Yes");
		}
		if (isBlacklistedOrDebarred(contractor.getStatus())) {
			if (StringUtils.isBlank(contractor.getBlacklistReason())) {
				errors.rejectValue("blacklistReason", "contractor.blacklistReason.required",
						"Blacklist Reason is mandatory when status is Blacklisted or Debarred");
			}
			if (StringUtils.isBlank(contractor.getOrderReference())) {
				errors.rejectValue("orderReference", "contractor.orderReference.required",
						"Order Reference is mandatory when status is Blacklisted or Debarred");
			}
		}

		if (StringUtils.isNotBlank(contractor.getWebsiteUrl())
				&& !contractor.getWebsiteUrl().trim().matches(FinancialConstants.WEBSITE_URL_REGEX)) {
			errors.rejectValue("websiteUrl", "contractor.websiteUrl.invalid", "Enter valid Website URL");
		}
		if (StringUtils.isNotBlank(contractor.getIfscCode())
				&& (existing == null || !contractor.getIfscCode().equalsIgnoreCase(StringUtils.trimToEmpty(existing.getIfscCode())))
				&& !contractor.getIfscCode().matches(FinancialConstants.IFSC_REGEX)) {
			errors.rejectValue("ifscCode", "contractor.ifscCode.invalid",
					"IFSC Code must be 11 characters (4 letters + 0 + 6 alphanumerics)");
		}
		if (StringUtils.isNotBlank(contractor.getBankAccount())
				&& (existing == null || !contractor.getBankAccount().equals(StringUtils.trimToEmpty(existing.getBankAccount())))
				&& !contractor.getBankAccount().matches(FinancialConstants.BANK_ACCOUNT_REGEX)) {
			errors.rejectValue("bankAccount", "contractor.bankAccount.invalid",
					"Bank Account Number must be 9 to 18 digits");
		}
	}

	@GetMapping(value = "/view/{id}")
	public String view(@PathVariable("id") final Long id, final Model model) {
		final Contractor contractor = contractorService.getById(id);
		prepareContractorForEditView(contractor, false);
		prepareNewForm(model);
		model.addAttribute(STR_CONTRACTOR, contractor);
		model.addAttribute("mode", "view");
		return VIEW;
	}

	@PostMapping(value = "/search/{mode}")
	public String search(@PathVariable("mode") @SanitizeHtml final String mode, final Model model) {
		final ContractorSearchRequest contractorSearchRequest = new ContractorSearchRequest();
		prepareNewForm(model);
		model.addAttribute(STR_CONTRACTOR_SEARCH_REQUEST, contractorSearchRequest);
		return SEARCH;

	}

	@PostMapping(value = "/ajaxsearch/{mode}", produces = MediaType.TEXT_PLAIN_VALUE)
	@ResponseBody
	public String ajaxsearch(@PathVariable("mode") @SanitizeHtml final String mode, final Model model,
			@Valid @ModelAttribute final ContractorSearchRequest contractorSearchRequest) {
		final List<Contractor> searchResultList = contractorService.search(contractorSearchRequest);
		return new StringBuilder("{ \"data\":").append(toSearchResultJson(searchResultList)).append("}").toString();
	}

	public Object toSearchResultJson(final Object object) {
		final GsonBuilder gsonBuilder = new GsonBuilder();
		final Gson gson = gsonBuilder.registerTypeAdapter(Contractor.class, new ContractorJsonAdaptor()).create();
		return gson.toJson(object);
	}

	@GetMapping(value = "/result/{id}/{mode}")
	public String result(@PathVariable("id") final Long id, @PathVariable("mode") @SanitizeHtml final String mode,
			final Model model) {
		final Contractor contractor = contractorService.getById(id);
		prepareContractorForEditView(contractor, false);
		model.addAttribute(STR_CONTRACTOR, contractor);
		model.addAttribute("mode", mode);
		return RESULT;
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

}
