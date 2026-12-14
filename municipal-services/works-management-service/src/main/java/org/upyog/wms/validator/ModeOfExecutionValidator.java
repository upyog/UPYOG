package org.upyog.wms.validator;

import static org.upyog.wms.util.WmsUtil.isBlank;
import static org.upyog.wms.util.WmsUtil.isTrue;
import static org.upyog.wms.util.WmsUtil.nn;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.egov.common.contract.request.RequestInfo;
import org.egov.tracer.model.CustomException;
import org.springframework.stereotype.Component;
import org.upyog.wms.constants.ErrorCodes;
import org.upyog.wms.constants.ModeOfExecutionMode;
import org.upyog.wms.constants.MoeConstants;
import org.upyog.wms.constants.ProcurementType;
import org.upyog.wms.constants.SellerRole;
import org.upyog.wms.repository.ActionPlanRepository;
import org.upyog.wms.repository.ActionPlanRepository.SearchResult;
import org.upyog.wms.repository.ModeOfExecutionRepository;
import org.upyog.wms.web.models.ActionPlan;
import org.upyog.wms.web.models.ActionPlanSearchCriteria;
import org.upyog.wms.web.models.ModeOfExecution;
import org.upyog.wms.web.models.ModeOfExecutionRequest;
import org.upyog.wms.web.models.ModeOfExecutionSearchCriteria;
import org.upyog.wms.web.models.MoeDocument;
import org.upyog.wms.web.models.Seller;
import org.upyog.wms.web.models.mdms.ModeExecutionMdmsData;
import org.upyog.wms.web.models.mdms.ModeExecutionMdmsData.Config;

/**
 * Validates every _create and _update of a Mode of Execution.
 *
 * <p>There is no draft/submission split here (no approval workflow), so request-level, eligibility
 * and domain rules all run in one pass. All violations are collected via {@link ValidationErrors}
 * so the client sees the full set in one response (key = RULE_ID:fieldPath).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ModeOfExecutionValidator {

    private static final Pattern GEM_ORDER_NO = Pattern.compile(MoeConstants.GEM_ORDER_NO_REGEX);
    private static final Pattern GSTIN        = Pattern.compile(MoeConstants.GSTIN_REGEX);
    private static final Pattern PAN          = Pattern.compile(MoeConstants.PAN_REGEX);
    private static final Pattern MOBILE       = Pattern.compile(MoeConstants.MOBILE_REGEX);
    private static final Pattern EMAIL        = Pattern.compile(MoeConstants.EMAIL_REGEX);

    private final ActionPlanRepository actionPlanRepository;
    private final ModeOfExecutionRepository moeRepository;

    /** Resolves the Action Plan Component that this MoE is attached to (used by the service too). */
    public record EligibleComponent(ActionPlan plan, String componentId, BigDecimal approvedAmount,
                                    Long planStart, Long planEnd) {
    }

    /** Entry point for _create. Expects {@code existing == null}. */
    public EligibleComponent validateCreate(ModeOfExecutionRequest request, ModeExecutionMdmsData masters) {
        return validate(request, null, masters);
    }

    /** Entry point for _update. Expects {@code existing != null} (loaded by the service). */
    public EligibleComponent validateUpdate(ModeOfExecutionRequest request, ModeOfExecution existing,
                                            ModeExecutionMdmsData masters) {
        if (existing == null) {
            throw new CustomException(ErrorCodes.MOE_NOT_FOUND,
                    "No Mode of Execution record found for the given id.");
        }
        return validate(request, existing, masters);
    }

    public void validateSearch(ModeOfExecutionSearchCriteria criteria) {
        ValidationErrors errors = new ValidationErrors();
        if (isBlank(criteria.getTenantId())) {
            errors.add(ErrorCodes.MOE_REQUIRED, "tenantId", "tenantId is mandatory.");
        }
        if (criteria.getProjectIds() == null || criteria.getProjectIds().isEmpty()
                || criteria.getProjectIds().stream().allMatch(id -> isBlank(id))) {
            errors.add(ErrorCodes.MOE_REQUIRED, "projectIds", "Project ID is mandatory.");
        }
        if (criteria.getSortOrder() != null
                && !"ASC".equalsIgnoreCase(criteria.getSortOrder())
                && !"DESC".equalsIgnoreCase(criteria.getSortOrder())) {
            errors.add(ErrorCodes.MOE_INVALID_SEARCH, "sortOrder", "sortOrder must be ASC or DESC.");
        }
        if (criteria.getFromDate() != null && criteria.getToDate() != null
                && criteria.getFromDate() > criteria.getToDate()) {
            errors.add(ErrorCodes.MOE_INVALID_SEARCH, "fromDate", "fromDate cannot be after toDate.");
        }
        errors.throwIfAny();
    }

    // ------------------------------------------------------------------
    //  Core
    // ------------------------------------------------------------------
    private EligibleComponent validate(ModeOfExecutionRequest request, ModeOfExecution existing,
                                       ModeExecutionMdmsData masters) {
        ValidationErrors errors = new ValidationErrors();
        ModeOfExecution moe = request.getModeOfExecution();
        if (moe == null) {
            errors.add(ErrorCodes.MOE_REQUIRED, "modeOfExecution", "ModeOfExecution payload is mandatory.");
            errors.throwIfAny();
        }
        validateImmutableOnUpdate(moe, existing, errors);
        validateMdmsConfiguration(masters);
        validateCore(moe, masters, errors);
        EligibleComponent eligible = validateEligibility(request.getRequestInfo(), moe, existing, errors);
        if (ModeOfExecutionMode.GEM.name().equalsIgnoreCase(moe.getModeOfExecution())) {
            validateGem(moe, eligible, masters, existing, errors);
        }
        errors.throwIfAny();
        return eligible;
    }

    private void validateImmutableOnUpdate(ModeOfExecution incoming, ModeOfExecution existing,
                                           ValidationErrors errors) {
        if (existing == null) {
            return;
        }
        immutable(errors, "actionPlanNumber", existing.getActionPlanNumber(), incoming.getActionPlanNumber());
        immutable(errors, "componentNumber",  existing.getComponentNumber(),  incoming.getComponentNumber());
        immutable(errors, "componentId",      existing.getComponentId(),      incoming.getComponentId());
        immutable(errors, "projectId",        existing.getProjectId(),        incoming.getProjectId());
    }

    private void immutable(ValidationErrors errors, String field, String expected, String actual) {
        if (actual != null && !Objects.equals(expected, actual)) {
            errors.add(ErrorCodes.MOE_IMMUTABLE_FIELD, field, field + " cannot be changed after _create.");
        }
    }

    private void validateCore(ModeOfExecution moe, ModeExecutionMdmsData masters, ValidationErrors errors) {
        require(errors, "tenantId",        moe.getTenantId());
        require(errors, "actionPlanId",    moe.getActionPlanId());
        require(errors, "actionPlanNumber", moe.getActionPlanNumber());
        require(errors, "componentId",     moe.getComponentId());
        require(errors, "componentNumber", moe.getComponentNumber());
        require(errors, "financialYear",   moe.getFinancialYear());
        require(errors, "modeOfExecution", moe.getModeOfExecution());
        require(errors, "justification",   moe.getJustification());
        require(errors, "executionOfficer", moe.getExecutionOfficer());
        require(errors, "remarks",         moe.getRemarks());

        master(errors, "modeOfExecution", moe.getModeOfExecution(), masters.modes());
        master(errors, "executionOfficer", moe.getExecutionOfficer(), masters.executionOfficers());
    }

    /**
     * FR-GEM-01: only components of an approved, latest-version Action Plan with no existing active MoE
     * are eligible. Looked up via {@link ActionPlanRepository} to avoid trusting client-sent ids.
     */
    private EligibleComponent validateEligibility(RequestInfo requestInfo, ModeOfExecution moe,
                                                  ModeOfExecution existing, ValidationErrors errors) {
        if (isBlank(moe.getTenantId()) || isBlank(moe.getActionPlanNumber())
                || isBlank(moe.getComponentNumber())) {
            return null;
        }
        ActionPlanSearchCriteria criteria = ActionPlanSearchCriteria.builder()
                .tenantId(moe.getTenantId())
                .actionPlanNumbers(List.of(moe.getActionPlanNumber()))
                .latestVersionOnly(true)
                .limit(1)
                .offset(0)
                .build();
        SearchResult result = actionPlanRepository.search(criteria, true);
        List<ActionPlan> plans = nn(result.actionPlans());
        if (plans.isEmpty()) {
            log.warn("MoE eligibility: no Action Plan found for actionPlanNumber={} tenantId={}",
                    moe.getActionPlanNumber(), moe.getTenantId());
            errors.add(ErrorCodes.MOE_COMPONENT_NOT_ELIGIBLE, "actionPlanNumber",
                    "No approved Action Plan found for the given actionPlanNumber.");
            return null;
        }
        ActionPlan plan = plans.get(0);
        if (!isBlank(moe.getActionPlanId()) && !Objects.equals(moe.getActionPlanId(), plan.getId())) {
            errors.add(ErrorCodes.MOE_COMPONENT_NOT_ELIGIBLE, "actionPlanId",
                    "actionPlanId does not match the Action Plan identified by actionPlanNumber.");
        }
        if (!MoeConstants.ACTION_PLAN_APPROVED.equalsIgnoreCase(plan.getStatus())) {
            log.warn("MoE eligibility: Action Plan {} is in status {} (expected APPROVED)",
                    moe.getActionPlanNumber(), plan.getStatus());
            errors.add(ErrorCodes.MOE_COMPONENT_NOT_ELIGIBLE, "actionPlanNumber",
                    "Action Plan is not in APPROVED status.");
            return null;
        }
        if (!isTrue(plan.getIsLatestVersion())) {
            log.warn("MoE eligibility: Action Plan {} is not the latest version", moe.getActionPlanNumber());
            errors.add(ErrorCodes.MOE_COMPONENT_NOT_ELIGIBLE, "actionPlanNumber",
                    "Only the latest approved version of the Action Plan is eligible.");
            return null;
        }
        Optional<org.upyog.wms.web.models.Component> component = nn(plan.getProjectDetails()).stream()
                .flatMap(pd -> nn(pd.getComponents()).stream())
                .filter(c -> moe.getComponentNumber().equals(c.getComponentNumber()))
                .findFirst();
        if (component.isEmpty()) {
            errors.add(ErrorCodes.MOE_COMPONENT_NOT_ELIGIBLE, "componentNumber",
                    "Component does not belong to the given Action Plan.");
            return null;
        }
        org.upyog.wms.web.models.Component c = component.get();
        if (!isBlank(moe.getComponentId()) && !Objects.equals(moe.getComponentId(), c.getId())) {
            errors.add(ErrorCodes.MOE_COMPONENT_NOT_ELIGIBLE, "componentId",
                    "componentId does not match the Component identified by componentNumber.");
        }
        if (!MoeConstants.COMPONENT_ACTIVE.equalsIgnoreCase(c.getStatus()) || !isTrue(c.getIsActive())) {
            errors.add(ErrorCodes.MOE_COMPONENT_NOT_ELIGIBLE, "componentNumber",
                    "Component is not active in the Action Plan.");
            return null;
        }
        // Active-MoE check: on _create no row may exist; on _update the existing row is allowed.
        ModeOfExecutionSearchCriteria existingCheck = ModeOfExecutionSearchCriteria.builder()
                .tenantId(moe.getTenantId())
                .componentNumbers(List.of(moe.getComponentNumber()))
                .limit(5)
                .offset(0)
                .build();
        ModeOfExecutionRepository.SearchResult existingMoes = moeRepository.search(existingCheck, false);
        boolean conflict = nn(existingMoes.modeOfExecutions()).stream()
                .anyMatch(x -> existing == null || !Objects.equals(existing.getId(), x.getId()));
        if (conflict) {
            log.warn("MoE eligibility: componentNumber={} already has an active MoE in tenantId={}",
                    moe.getComponentNumber(), moe.getTenantId());
            errors.add(ErrorCodes.MOE_COMPONENT_NOT_ELIGIBLE, "componentNumber",
                    "Component already has an active Mode of Execution.");
            return null;
        }
        // Use planDetails[0] time range if present (same convention used by Action Plan DP delivery rule).
        Long start = null;
        Long end   = null;
        if (plan.getProjectDetails() != null && !plan.getProjectDetails().isEmpty()) {
            start = plan.getProjectDetails().get(0).getStartDate();
            end   = plan.getProjectDetails().get(0).getEndDate();
        }
        return new EligibleComponent(plan, c.getId(), c.getApprovedAmount(), start, end);
    }

    // ------------------------------------------------------------------
    //  GeM
    // ------------------------------------------------------------------
    private void validateGem(ModeOfExecution moe, EligibleComponent eligible, ModeExecutionMdmsData masters,
                             ModeOfExecution existing, ValidationErrors errors) {
        Config config = masters.config();
        require(errors, "procurementType", moe.getProcurementType());
        master(errors, "procurementType", moe.getProcurementType(), masters.procurementTypes());
        if (moe.getEstimatedValue() == null || moe.getEstimatedValue().signum() <= 0) {
            errors.add(ErrorCodes.MOE_REQUIRED, "estimatedValue",
                    "Estimated Procurement Value is mandatory.");
            return;
        }
        BigDecimal approved = eligible == null ? null : eligible.approvedAmount();
        if (approved != null && moe.getEstimatedValue().compareTo(approved) > 0) {
            // FR-6: overage is allowed when the user supplies a dedicated justification AND
            // at least one active supporting document (MDMS document type OVERAGE_SUPPORTING).
            if (isBlank(moe.getOverageJustification())) {
                errors.add(ErrorCodes.MOE_REQUIRED, "overageJustification",
                        "Justification is mandatory when Estimated Value exceeds the Approved Component Amount ("
                                + approved.toPlainString() + ").");
            }
            boolean hasSupportingDoc = nn(moe.getDocuments()).stream()
                    .anyMatch(d -> !Boolean.FALSE.equals(d.getIsActive())
                            && !isBlank(d.getFileStoreId())
                            && "OVERAGE_SUPPORTING".equalsIgnoreCase(d.getDocumentType()));
            if (!hasSupportingDoc) {
                errors.add(ErrorCodes.MOE_DOCUMENT_REQUIRED, "documents.overageSupporting",
                        "Upload at least one supporting document when Estimated Value exceeds the Approved Component Amount.");
            }
        }
        ProcurementType pt = parsePt(moe.getProcurementType(), errors);
        if (pt == null) {
            return;
        }
        validatePtRange(pt, moe.getEstimatedValue(), config, errors);
        switch (pt) {
            case DP -> validateDp(moe, eligible, masters, existing, errors);
            case L1 -> validateL1(moe, eligible, masters, existing, errors);
            case BID -> validateBid(moe, eligible, masters, existing, errors);
        }
        validateSelectedSellerContact(moe, errors);
        validateDocuments(moe, pt, masters, errors);
    }

    private ProcurementType parsePt(String raw, ValidationErrors errors) {
        try {
            return ProcurementType.valueOf(raw.toUpperCase(java.util.Locale.ROOT));
        } catch (IllegalArgumentException e) {
            errors.add(ErrorCodes.MOE_INVALID_MASTER, "procurementType",
                    "procurementType must be one of DP / L1 / BID.");
            return null;
        }
    }

    private void validatePtRange(ProcurementType pt, BigDecimal value, Config config, ValidationErrors errors) {
        BigDecimal dp = BigDecimal.valueOf(config.directPurchaseLimit());
        BigDecimal l1 = BigDecimal.valueOf(config.l1PurchaseLimit());
        switch (pt) {
            case DP -> {
                if (value.compareTo(dp) > 0) {
                    errors.add(ErrorCodes.MOE_PROCUREMENT_TYPE_OUT_OF_RANGE, "procurementType",
                            "Direct Purchase is allowed only up to " + dp.toPlainString() + ".");
                }
            }
            case L1 -> {
                if (value.compareTo(dp) <= 0 || value.compareTo(l1) > 0) {
                    errors.add(ErrorCodes.MOE_PROCUREMENT_TYPE_OUT_OF_RANGE, "procurementType",
                            "L1 Purchase is allowed only above " + dp.toPlainString()
                                    + " and up to " + l1.toPlainString() + ".");
                }
            }
            case BID -> {
                if (value.compareTo(l1) <= 0 && !config.bidAllowedAtAnyValue()) {
                    errors.add(ErrorCodes.MOE_PROCUREMENT_TYPE_OUT_OF_RANGE, "procurementType",
                            "Bid is allowed only above " + l1.toPlainString() + ".");
                }
            }
        }
    }

    // ---- DP ----
    private void validateDp(ModeOfExecution moe, EligibleComponent eligible, ModeExecutionMdmsData masters,
                            ModeOfExecution existing, ValidationErrors errors) {
        Config config = masters.config();
        validateItemBlock(moe, masters, errors);
        BigDecimal total = calculatedTotal(moe);
        if (total != null && total.compareTo(BigDecimal.valueOf(config.directPurchaseLimit())) > 0) {
            errors.add(ErrorCodes.MOE_PROCUREMENT_TYPE_OUT_OF_RANGE, "totalValue",
                    "Total value exceeds the Direct Purchase limit.");
        }
        validateOrderBlock(moe, existing, errors);
        if (isBlank(moe.getConsigneeDetails())) {
            errors.add(ErrorCodes.MOE_REQUIRED, "consigneeDetails", "Consignee details are mandatory for DP.");
        }
        if (moe.getDeliveryDate() == null) {
            errors.add(ErrorCodes.MOE_REQUIRED, "deliveryDate", "Delivery date is mandatory for DP.");
        } else if (eligible != null && eligible.planStart() != null && eligible.planEnd() != null
                && (moe.getDeliveryDate() < eligible.planStart() || moe.getDeliveryDate() > eligible.planEnd())) {
            errors.add(ErrorCodes.MOE_INVALID_DATE, "deliveryDate",
                    "Delivery date must be within the Action Plan time range.");
        }
        if (moe.getAmountPaid() == null || moe.getAmountPaid().signum() <= 0) {
            errors.add(ErrorCodes.MOE_REQUIRED, "amountPaid", "Amount paid is mandatory for DP.");
        } else {
            BigDecimal ceiling = BigDecimal.valueOf(config.directPurchaseLimit());
            if (eligible != null && eligible.approvedAmount() != null
                    && eligible.approvedAmount().compareTo(ceiling) < 0) {
                ceiling = eligible.approvedAmount();
            }
            if (moe.getAmountPaid().compareTo(ceiling) >= 0) {
                errors.add(ErrorCodes.MOE_INVALID_AMOUNT, "amountPaid",
                        "Amount paid must be less than " + ceiling.toPlainString()
                                + " (DP limit or approved amount, whichever is lower).");
            }
        }
        validateSelectedSellerPresent(moe, errors);
    }

    // ---- L1 ----
    private void validateL1(ModeOfExecution moe, EligibleComponent eligible, ModeExecutionMdmsData masters,
                            ModeOfExecution existing, ValidationErrors errors) {
        Config config = masters.config();
        validateItemBlock(moe, masters, errors);
        BigDecimal total = calculatedTotal(moe);
        if (total != null) {
            BigDecimal dp = BigDecimal.valueOf(config.directPurchaseLimit());
            BigDecimal l1 = BigDecimal.valueOf(config.l1PurchaseLimit());
            if (total.compareTo(dp) <= 0 || total.compareTo(l1) > 0) {
                errors.add(ErrorCodes.MOE_PROCUREMENT_TYPE_OUT_OF_RANGE, "totalValue",
                        "Total order value must be above " + dp.toPlainString()
                                + " and up to " + l1.toPlainString() + ".");
            }
            if (eligible != null && eligible.approvedAmount() != null
                    && total.compareTo(eligible.approvedAmount()) > 0) {
                errors.add(ErrorCodes.MOE_VALUE_EXCEEDS_APPROVED, "totalValue",
                        "Total value exceeds the Approved Component Amount.");
            }
        }
        validateOrderBlock(moe, existing, errors);

        List<Seller> compared = nn(moe.getSellers()).stream()
                .filter(s -> SellerRole.COMPARED.name().equals(s.getSellerRole()))
                .filter(s -> !isBlank(s.getSellerName()) && s.getUnitPrice() != null
                        && s.getUnitPrice().signum() > 0)
                .toList();
        if (compared.size() < config.minimumL1SellerCount() && isBlank(moe.getL1Justification())) {
            errors.add(ErrorCodes.MOE_FEW_SELLERS_JUSTIFICATION, "sellers",
                    "Fewer than " + config.minimumL1SellerCount() + " comparable sellers; a justification is mandatory.");
        }
        long distinctNames = compared.stream().map(Seller::getSellerName).map(String::trim).distinct().count();
        if (distinctNames < compared.size()) {
            errors.add(ErrorCodes.MOE_DUPLICATE_SELLER, "sellers",
                    "Comparable sellers must be different (duplicate seller found).");
        }
        // L1 = lowest unit price among compared sellers
        BigDecimal min = compared.stream().map(Seller::getUnitPrice).reduce(null, (a, b) -> {
            if (a == null) return b;
            if (b == null) return a;
            return a.compareTo(b) < 0 ? a : b;
        });
        if (min != null) {
            List<Seller> tied = compared.stream()
                    .filter(s -> min.compareTo(s.getUnitPrice()) == 0).toList();
            if (tied.size() > 1 && isBlank(moe.getTieBreakRemark())) {
                errors.add(ErrorCodes.MOE_TIE_REMARK_REQUIRED, "tieBreakRemark",
                        "Equal lowest prices found; tie-break remark is mandatory.");
            }
            Seller selected = selectedSeller(moe);
            Seller l1Row = tied.isEmpty() ? null : tied.get(0);
            if (selected != null && l1Row != null
                    && !Objects.equals(trimmed(selected.getSellerName()), trimmed(l1Row.getSellerName()))) {
                errors.add(ErrorCodes.MOE_SELECTED_SELLER_MUST_BE_L1, "sellers.selected",
                        "Selected seller must be the L1 seller (" + l1Row.getSellerName() + ").");
            }
        }
        validateSelectedSellerPresent(moe, errors);
    }

    // ---- BID ----
    private void validateBid(ModeOfExecution moe, EligibleComponent eligible, ModeExecutionMdmsData masters,
                             ModeOfExecution existing, ValidationErrors errors) {
        Config config = masters.config();
        if (isBlank(moe.getIsFreshBid())) {
            errors.add(ErrorCodes.MOE_REQUIRED, "isFreshBid",
                    "Select YES for Fresh Bid or NO for Scrap Bid.");
        } else if (!"YES".equalsIgnoreCase(moe.getIsFreshBid())
                && !"NO".equalsIgnoreCase(moe.getIsFreshBid())) {
            errors.add(ErrorCodes.MOE_INVALID_FORMAT, "isFreshBid",
                    "isFreshBid must be YES or NO.");
        } else if ("NO".equalsIgnoreCase(moe.getIsFreshBid())) {
            validateScrapBid(moe, errors);
        }
        require(errors, "bidType", moe.getBidType());
        master(errors, "bidType", moe.getBidType(), masters.bidTypes());
        require(errors, "gemBidNumber", moe.getGemBidNumber());
        require(errors, "scopeOfWork", moe.getScopeOfWork());
        if (moe.getBidPublishDate() == null) {
            errors.add(ErrorCodes.MOE_REQUIRED, "bidPublishDate", "Bid publish date is mandatory.");
        } else if (moe.getBidPublishDate() > System.currentTimeMillis()) {
            errors.add(ErrorCodes.MOE_INVALID_DATE, "bidPublishDate", "Publish date cannot be in the future.");
        }
        long minBidMillis = (long) config.minimumBidPeriodDays() * 24 * 60 * 60 * 1000;
        if (moe.getBidPublishDate() != null && moe.getBidEndDate() != null
                && moe.getBidEndDate() < moe.getBidPublishDate() + minBidMillis) {
            errors.add(ErrorCodes.MOE_BID_DATES_INVALID, "bidEndDate",
                    "Bid End Date must be at least " + config.minimumBidPeriodDays() + " days after Publish Date.");
        }
        if (moe.getBidEndDate() != null && moe.getBidOpeningDate() != null
                && moe.getBidOpeningDate() < moe.getBidEndDate()) {
            errors.add(ErrorCodes.MOE_BID_DATES_INVALID, "bidOpeningDate",
                    "Opening date cannot be before Bid End Date.");
        }
        if (moe.getBidValidityDays() == null
                || moe.getBidValidityDays() < config.minimumBidValidityDays()
                || moe.getBidValidityDays() > config.maximumBidValidityDays()) {
            errors.add(ErrorCodes.MOE_INVALID_FORMAT, "bidValidityDays",
                    "Bid validity must be between " + config.minimumBidValidityDays() + " and "
                            + config.maximumBidValidityDays() + " days.");
        }
        if (isBlank(moe.getEmdApplicable())) {
            errors.add(ErrorCodes.MOE_REQUIRED, "emdApplicable", "EMD Applicable is mandatory.");
        } else if ("Yes".equalsIgnoreCase(moe.getEmdApplicable())
                && (moe.getEmdAmount() == null || moe.getEmdAmount().signum() <= 0)) {
            errors.add(ErrorCodes.MOE_EMD_AMOUNT_REQUIRED, "emdAmount",
                    "EMD Amount is mandatory and must be > 0 when EMD Applicable = Yes.");
        }
        List<Seller> bidders = nn(moe.getSellers()).stream()
                .filter(s -> SellerRole.BIDDER.name().equals(s.getSellerRole()))
                .filter(s -> !isBlank(s.getSellerName()) && s.getQuotedPrice() != null)
                .toList();
        bidders.forEach(b -> master(errors, "sellers.bidders.technicalStatus", b.getTechnicalStatus(),
                masters.bidderTechnicalStatuses()));
        List<Seller> qualified = bidders.stream()
                .filter(s -> "Qualified".equalsIgnoreCase(s.getTechnicalStatus()))
                .toList();
        if (qualified.size() < config.minimumQualifiedBidderCount()) {
            errors.add(ErrorCodes.MOE_REQUIRED, "sellers.bidders",
                    "At least " + config.minimumQualifiedBidderCount()
                            + " technically qualified bidder(s) are required.");
        }
        long disqualifiedWithoutReason = bidders.stream()
                .filter(s -> "Disqualified".equalsIgnoreCase(s.getTechnicalStatus()))
                .filter(s -> isBlank(s.getDisqualificationReason()))
                .count();
        if (disqualifiedWithoutReason > 0) {
            errors.add(ErrorCodes.MOE_REQUIRED, "sellers.bidders.reason",
                    "Provide a reason for every disqualified bidder.");
        }
        if (bidders.size() < config.minimumBidderCount() && isBlank(moe.getFewBidsJustification())) {
            errors.add(ErrorCodes.MOE_FEW_BIDS_JUSTIFICATION, "fewBidsJustification",
                    "Fewer than " + config.minimumBidderCount()
                            + " bids received; a justification note is mandatory.");
        }
        // Awarded = qualified L1 (lowest quoted price)
        Seller awarded = qualified.stream()
                .min((a, b) -> a.getQuotedPrice().compareTo(b.getQuotedPrice())).orElse(null);
        Seller selected = selectedSeller(moe);
        if (awarded != null && selected != null
                && !Objects.equals(trimmed(selected.getSellerName()), trimmed(awarded.getSellerName()))) {
            errors.add(ErrorCodes.MOE_SELECTED_SELLER_MUST_BE_L1, "sellers.selected",
                    "Awarded bidder must be the qualified L1 (" + awarded.getSellerName() + ").");
        }
        if (moe.getAwardedValue() != null && eligible != null && eligible.approvedAmount() != null
                && moe.getAwardedValue().compareTo(eligible.approvedAmount()) > 0) {
            errors.add(ErrorCodes.MOE_VALUE_EXCEEDS_APPROVED, "awardedValue",
                    "Awarded value cannot exceed the Approved Component Amount.");
        }
        if (config.performanceSecurityRequired()
                && (moe.getPerformanceSecurityAmount() == null
                || moe.getPerformanceSecurityAmount().signum() <= 0)) {
            errors.add(ErrorCodes.MOE_PERFORMANCE_SECURITY_REQUIRED, "performanceSecurityAmount",
                    "Performance Security is required as per configuration.");
        }
        if (!isBlank(moe.getPerformanceSecurityInstrument())) {
            master(errors, "performanceSecurityInstrument", moe.getPerformanceSecurityInstrument(),
                    masters.performanceSecurityInstruments());
        }
        validateSelectedSellerPresent(moe, errors);
    }

    /** Scrap Bid flow (Required Changes #8, isFreshBid = false). */
    private void validateScrapBid(ModeOfExecution moe, ValidationErrors errors) {
        if (moe.getBidPublishDate() == null) {
            errors.add(ErrorCodes.MOE_REQUIRED, "bidPublishDate", "Bid Publish Date is mandatory.");
        }
        if (moe.getBidOpeningDate() == null) {
            errors.add(ErrorCodes.MOE_REQUIRED, "bidOpeningDate", "Opening Date is mandatory.");
        }
        if (moe.getBidEndDate() == null) {
            errors.add(ErrorCodes.MOE_REQUIRED, "bidEndDate", "End Date is mandatory.");
        }
        if (moe.getBidValidityDays() == null) {
            errors.add(ErrorCodes.MOE_REQUIRED, "bidValidityDays", "Bid Validity is mandatory.");
        }
        if (moe.getExtensionRenewal() == null) {
            errors.add(ErrorCodes.MOE_REQUIRED, "extensionRenewal",
                    "Select whether this is an Extension / Renewal (Yes / No).");
        } else if (!"YES".equalsIgnoreCase(moe.getExtensionRenewal())
                && !"NO".equalsIgnoreCase(moe.getExtensionRenewal())) {
            errors.add(ErrorCodes.MOE_INVALID_FORMAT, "extensionRenewal",
                    "extensionRenewal must be YES or NO.");
        } else if ("YES".equalsIgnoreCase(moe.getExtensionRenewal())) {
            if (moe.getExtendedPeriodDays() == null || moe.getExtendedPeriodDays() <= 0) {
                errors.add(ErrorCodes.MOE_REQUIRED, "extendedPeriodDays",
                        "Extended Period (days) is mandatory when Extension / Renewal = Yes.");
            }
        } else if (moe.getExtendedPeriodDays() != null) {
            errors.add(ErrorCodes.MOE_INVALID_FORMAT, "extendedPeriodDays",
                    "Extended Period must be empty when Extension / Renewal = No.");
        }
        if (isBlank(moe.getScrapBidJustification())) {
            errors.add(ErrorCodes.MOE_REQUIRED, "scrapBidJustification",
                    "Justification is mandatory on the Scrap Bid flow.");
        }
        boolean hasSupportingDoc = nn(moe.getDocuments()).stream()
                .anyMatch(d -> !Boolean.FALSE.equals(d.getIsActive())
                        && !isBlank(d.getFileStoreId())
                        && "SCRAP_BID_SUPPORTING".equalsIgnoreCase(d.getDocumentType()));
        if (!hasSupportingDoc) {
            errors.add(ErrorCodes.MOE_DOCUMENT_REQUIRED, "documents.scrapBidSupporting",
                    "Upload at least one Scrap Bid supporting document.");
        }
    }

    // ---- Shared helpers ----
    private void validateItemBlock(ModeOfExecution moe, ModeExecutionMdmsData masters,
                                   ValidationErrors errors) {
        require(errors, "gemCategory", moe.getGemCategory());
        master(errors, "gemCategory", moe.getGemCategory(), masters.gemCategories().keySet());
        if ("Goods".equalsIgnoreCase(moe.getGemCategory())) {
            require(errors, "productCategory", moe.getProductCategory());
            require(errors, "subCategory", moe.getSubCategory());
            Map<String, Set<String>> products = mapValueIgnoreCase(
                    masters.gemCategories(), moe.getGemCategory());
            if (products == null) {
                products = Map.of();
            }
            master(errors, "productCategory", moe.getProductCategory(), products.keySet());
            Set<String> subCategories = mapValueIgnoreCase(products, moe.getProductCategory());
            master(errors, "subCategory", moe.getSubCategory(),
                    subCategories == null ? Set.of() : subCategories);
        }
        String desc = moe.getItemDescription();
        if (desc == null || desc.length() < 50 || desc.length() > 500) {
            errors.add(ErrorCodes.MOE_INVALID_FORMAT, "itemDescription",
                    "Item description must be 50 to 500 characters.");
        }
        if (moe.getQuantity() == null || moe.getQuantity().signum() <= 0) {
            errors.add(ErrorCodes.MOE_REQUIRED, "quantity", "Quantity must be greater than 0.");
        }
        require(errors, "unit", moe.getUnit());
        master(errors, "unit", moe.getUnit(), masters.units());
        if (moe.getUnitPrice() == null || moe.getUnitPrice().signum() <= 0) {
            errors.add(ErrorCodes.MOE_REQUIRED, "unitPrice", "Unit price must be greater than 0.");
        }
        if (moe.getGstPercent() == null) {
            errors.add(ErrorCodes.MOE_REQUIRED, "gstPercent", "GST percentage is mandatory.");
        } else if (!masters.config().allowedGstPercentages().isEmpty()
                && masters.config().allowedGstPercentages().stream()
                .noneMatch(v -> v.compareTo(moe.getGstPercent()) == 0)) {
            errors.add(ErrorCodes.MOE_INVALID_MASTER, "gstPercent",
                    "GST percentage is not active in MDMS.");
        }
    }

    private void validateOrderBlock(ModeOfExecution moe, ModeOfExecution existing, ValidationErrors errors) {
        if (isBlank(moe.getGemOrderNumber())) {
            errors.add(ErrorCodes.MOE_REQUIRED, "gemOrderNumber", "GeM Order No. is mandatory.");
        } else if (!GEM_ORDER_NO.matcher(moe.getGemOrderNumber()).matches()) {
            errors.add(ErrorCodes.MOE_INVALID_FORMAT, "gemOrderNumber",
                    "GeM Order No. must be 10-30 alphanumeric characters.");
        } else {
            String excludeId = existing == null ? null : existing.getId();
            if (moeRepository.isOrderNumberUsed(moe.getGemOrderNumber(), excludeId)) {
                errors.add(ErrorCodes.MOE_ORDER_NO_DUPLICATE, "gemOrderNumber",
                        "This GeM Order No. is already used elsewhere.");
            }
        }
        if (moe.getOrderDate() == null) {
            errors.add(ErrorCodes.MOE_REQUIRED, "orderDate", "Order date is mandatory.");
        } else if (moe.getOrderDate() > System.currentTimeMillis()) {
            errors.add(ErrorCodes.MOE_INVALID_DATE, "orderDate", "Order date cannot be in the future.");
        }
    }

    private void validateSelectedSellerPresent(ModeOfExecution moe, ValidationErrors errors) {
        List<Seller> selectedRows = nn(moe.getSellers()).stream()
                .filter(s -> SellerRole.SELECTED.name().equals(s.getSellerRole()))
                .filter(s -> isTrue(s.getIsSelected()))
                .toList();
        if (selectedRows.size() != 1) {
            errors.add(ErrorCodes.MOE_REQUIRED, "sellers.selected",
                    "Exactly one SELECTED seller row is mandatory.");
            return;
        }
        Seller selected = selectedRows.get(0);
        require(errors, "sellers.selected.sellerName", selected.getSellerName());
        if (isBlank(selected.getGemSellerId())) {
            errors.add(ErrorCodes.MOE_REQUIRED, "sellers.selected.gemSellerId",
                    "GeM Seller ID of the selected vendor is mandatory.");
        }
    }

    private void validateSelectedSellerContact(ModeOfExecution moe, ValidationErrors errors) {
        Seller selected = selectedSeller(moe);
        if (selected == null) {
            return;
        }
        if (!isBlank(selected.getGstin()) && !GSTIN.matcher(selected.getGstin().toUpperCase()).matches()) {
            errors.add(ErrorCodes.MOE_INVALID_FORMAT, "sellers.selected.gstin",
                    "Enter a valid 15-character GSTIN.");
        }
        if (!isBlank(selected.getPan()) && !PAN.matcher(selected.getPan().toUpperCase()).matches()) {
            errors.add(ErrorCodes.MOE_INVALID_FORMAT, "sellers.selected.pan",
                    "Enter a valid PAN (format ABCDE1234F).");
        }
        if (!isBlank(selected.getMobile()) && !MOBILE.matcher(selected.getMobile()).matches()) {
            errors.add(ErrorCodes.MOE_INVALID_FORMAT, "sellers.selected.mobile",
                    "Mobile must be 10 digits starting with 6-9.");
        }
        if (!isBlank(selected.getEmail()) && !EMAIL.matcher(selected.getEmail()).matches()) {
            errors.add(ErrorCodes.MOE_INVALID_FORMAT, "sellers.selected.email",
                    "Enter a valid email address.");
        }
    }

    private void validateDocuments(ModeOfExecution moe, ProcurementType pt, ModeExecutionMdmsData masters,
                                   ValidationErrors errors) {
        List<String> mandatory = masters.documentRules().values().stream()
                .filter(rule -> rule.required() && containsIgnoreCase(rule.procurementTypes(), pt.name()))
                .map(ModeExecutionMdmsData.DocumentRule::code).toList();
        List<MoeDocument> docs = nn(moe.getDocuments()).stream()
                .filter(d -> !isBlank(d.getDocumentType()) && !isBlank(d.getFileStoreId()))
                .toList();
        docs.forEach(d -> master(errors, "documents.documentType", d.getDocumentType(),
                masters.documentRules().keySet()));
        for (String type : mandatory) {
            boolean present = docs.stream().anyMatch(d -> type.equalsIgnoreCase(d.getDocumentType()));
            if (!present) {
                errors.add(ErrorCodes.MOE_DOCUMENT_REQUIRED, "documents." + type,
                        type + " document is mandatory for " + pt.name() + ".");
            }
        }
        // maximumDocuments is a per-document-type limit. Mandatory types must be present,
        // while additional active MDMS document types remain allowed.
        docs.stream()
                .collect(java.util.stream.Collectors.groupingBy(
                        d -> d.getDocumentType().toUpperCase(java.util.Locale.ROOT),
                        java.util.stream.Collectors.counting()))
                .forEach((type, count) -> {
                    if (count > masters.config().maximumDocuments()) {
                        errors.add(ErrorCodes.MOE_DOCUMENT_LIMIT, "documents." + type,
                                "At most " + masters.config().maximumDocuments()
                                        + " documents are allowed for document type " + type + ".");
                    }
                });
    }

    private Seller selectedSeller(ModeOfExecution moe) {
        return nn(moe.getSellers()).stream()
                .filter(s -> SellerRole.SELECTED.name().equals(s.getSellerRole()))
                .filter(s -> isTrue(s.getIsSelected()))
                .findFirst().orElse(null);
    }

    private static String trimmed(String s) {
        return s == null ? null : s.trim();
    }

    private static void require(ValidationErrors errors, String field, String value) {
        if (isBlank(value)) {
            errors.add(ErrorCodes.MOE_REQUIRED, field, field + " is mandatory.");
        }
    }

    private void validateMdmsConfiguration(ModeExecutionMdmsData masters) {
        if (masters == null || masters.config() == null
                || masters.modes().isEmpty() || masters.procurementTypes().isEmpty()
                || masters.gemCategories().isEmpty() || masters.units().isEmpty()
                || masters.bidTypes().isEmpty() || masters.executionOfficers().isEmpty()
                || masters.bidderTechnicalStatuses().isEmpty() || masters.documentRules().isEmpty()) {
            throw new CustomException(ErrorCodes.CONFIG_MISSING,
                    "Mode of Execution MDMS masters/configuration are missing or inactive.");
        }
        Config c = masters.config();
        if (c.directPurchaseLimit() <= 0 || c.l1PurchaseLimit() <= c.directPurchaseLimit()
                || c.minimumL1SellerCount() <= 0 || c.minimumBidderCount() <= 0
                || c.minimumQualifiedBidderCount() <= 0
                || c.minimumQualifiedBidderCount() > c.minimumBidderCount()
                || c.minimumBidPeriodDays() <= 0 || c.minimumBidValidityDays() <= 0
                || c.maximumBidValidityDays() < c.minimumBidValidityDays()
                || c.maximumDocuments() <= 0 || c.maximumDocumentSizeMb() <= 0) {
            throw new CustomException(ErrorCodes.CONFIG_MISSING,
                    "ModeExecutionConfig contains invalid limits.");
        }
    }

    private static void master(ValidationErrors errors, String field, String value, Set<String> activeCodes) {
        if (!isBlank(value) && !containsIgnoreCase(activeCodes, value)) {
            errors.add(ErrorCodes.MOE_INVALID_MASTER, field,
                    field + " is not an active MDMS value.");
        }
    }

    private static boolean containsIgnoreCase(Set<String> values, String expected) {
        return expected != null && values != null
                && values.stream().anyMatch(value -> value.equalsIgnoreCase(expected));
    }

    private static <T> T mapValueIgnoreCase(Map<String, T> values, String key) {
        if (values == null || key == null) {
            return null;
        }
        return values.entrySet().stream()
                .filter(entry -> entry.getKey().equalsIgnoreCase(key))
                .map(Map.Entry::getValue).findFirst().orElse(null);
    }

    private static BigDecimal calculatedTotal(ModeOfExecution moe) {
        if (moe.getQuantity() == null || moe.getUnitPrice() == null) {
            return null;
        }
        BigDecimal gst = moe.getGstPercent() == null ? BigDecimal.ZERO : moe.getGstPercent();
        BigDecimal factor = BigDecimal.ONE.add(
                gst.divide(BigDecimal.valueOf(100), 6, RoundingMode.HALF_UP));
        return moe.getQuantity().multiply(moe.getUnitPrice()).multiply(factor)
                .setScale(2, RoundingMode.HALF_UP);
    }
}