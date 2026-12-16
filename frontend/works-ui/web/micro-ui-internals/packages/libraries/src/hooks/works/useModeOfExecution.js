import { useQuery, useMutation, useQueryClient } from "@tanstack/react-query";
import fallbackMasters from "./masters/modeOfExecutionMasters.json";
import worksFallbackMasters from "./masters/worksMasters.json";

const pickActive = (list, fallback) => {
  if (Array.isArray(list) && list.length > 0) {
    const active = list.filter((item) => item && item.active !== false);
    if (active.length > 0) return active;
  }
  return fallback;
};

const toEpoch = (dateStr) => {
  if (dateStr == null || dateStr === "") return null;
  if (typeof dateStr === "number") return dateStr;
  const parsed = Date.parse(dateStr);
  return Number.isNaN(parsed) ? null : parsed;
};

const epochToIsoDate = (val) => {
  if (!val) return "";
  if (typeof val === "string" && /^\d{4}-\d{2}-\d{2}/.test(val)) return val.slice(0, 10);
  const d = new Date(Number(val));
  if (Number.isNaN(d.getTime())) return "";
  return d.toISOString().slice(0, 10);
};

const toNum = (val) => {
  if (val == null || val === "") return null;
  const n = Number(val);
  return Number.isNaN(n) ? null : n;
};

const uploadFileIfNeeded = async (fileObj, tenantId) => {
  if (!fileObj) return null;
  if (fileObj.fileStoreId) {
    return {
      fileStoreId: fileObj.fileStoreId,
      fileName: fileObj.fileName || fileObj.name || "document.pdf",
    };
  }
  const rawFile = fileObj.file || (fileObj instanceof File ? fileObj : null);
  if (!rawFile) return null;
  const res = await Digit.UploadServices.Filestorage("WORKS", rawFile, tenantId);
  const fileStoreId = res?.data?.files?.[0]?.fileStoreId || null;
  if (!fileStoreId) return null;
  return {
    fileStoreId,
    fileName: rawFile.name || fileObj.name || "document.pdf",
  };
};

// Form field name -> Backend documentType enum mapping
export const MOE_DOCUMENT_FIELDS = [
  { field: "docOrderCopy", documentType: "ORDER_COPY" },
  { field: "docComparisonSheet", documentType: "COMPARISON_SHEET" },
  { field: "docFinanceApproval", documentType: "FINANCE_APPROVAL" },
  { field: "docContractOrder", documentType: "CONTRACT_ORDER" },
  { field: "docOrderSummary", documentType: "ORDER_SUMMARY" },
  { field: "docFinancialDetails", documentType: "FINANCIAL_DETAILS" },
  { field: "docSanctionOrder", documentType: "SANCTION_ORDER" },
  { field: "docBidDocument", documentType: "BID_DOCUMENT" },
  { field: "docApprovalNote", documentType: "APPROVAL_NOTE" },
  { field: "docPreBidMeeting", documentType: "PRE_BID_MEETING_CORRIGENDUM" },
  { field: "docTenderCommittee", documentType: "TENDER_COMMITTEE_DETAILS" },
  { field: "docTer", documentType: "TECHNICAL_EVALUATION_REPORT" },
  { field: "docAwardCopy", documentType: "AWARD_COPY" },
  { field: "exceededAmountDoc", documentType: "OVERAGE_SUPPORTING" },
  { field: "instrumentSupportingDoc", documentType: "BID_INSTRUMENT", single: true },
  { field: "scrapBidSupportingDocs", documentType: "SCRAP_BID_SUPPORTING" },
];

/**
 * Transforms FormBuilder values + Action Plan context into the exact
 * { ModeOfExecution: { ... } } payload expected by:
 *   POST /works-management-service/mode-of-execution/v1/_create
 *   POST /works-management-service/mode-of-execution/v1/_update
 */
export const buildModeOfExecutionPayload = async ({
  values = {},
  tenantId,
  actionPlan = {},
  project = {},
  component = {},
  existingRecord = null,
  isDraft = false,
}) => {
  const mode = values.mode;
  const ptype = mode === "GEM" ? values.procurementType : null;

  // 1. Upload & flatten all document fields into documents[]
  const documents = [];
  for (const { field, documentType } of MOE_DOCUMENT_FIELDS) {
    const rawList = values[field];
    const items = Array.isArray(rawList) ? rawList : rawList ? [rawList] : [];
    for (const item of items) {
      const uploaded = await uploadFileIfNeeded(item, tenantId);
      if (uploaded?.fileStoreId) {
        const docName = item?.documentName?.trim();
        documents.push({
          ...(item.id ? { id: item.id } : {}),
          ...(existingRecord?.id ? { moeId: existingRecord.id, tenantId } : {}),
          documentType,
          fileStoreId: uploaded.fileStoreId,
          fileName: uploaded.fileName,
          ...(docName ? { documentName: docName } : {}),
          isActive: true,
        });
      }
    }
  }

  const resolveSellerName = (val) => {
    if (!val) return val;
    const match = (fallbackMasters.ContractorMaster || []).find(
      (c) => c.code === val || c.name === val
    );
    return match ? match.name : val;
  };

  // 2. Build sellers[] array (COMPARED / BIDDER + SELECTED)
  const sellers = [];

  if (ptype === "L1" && Array.isArray(values.sellersCompared)) {
    values.sellersCompared.forEach((s) => {
      if (!s?.sellerName) return;
      sellers.push({
        ...(s.id ? { id: s.id } : {}),
        ...(existingRecord?.id ? { moeId: existingRecord.id, tenantId } : {}),
        sellerRole: "COMPARED",
        isSelected: false,
        sellerName: resolveSellerName(s.sellerName),
        make: s.makeOem || null,
        unit: s.unit || null,
        unitPrice: toNum(s.unitPrice),
        isActive: true,
      });
    });
  }

  if (ptype === "BID" && Array.isArray(values.bidders)) {
    values.bidders.forEach((b) => {
      if (!b?.bidderName) return;
      sellers.push({
        ...(b.id ? { id: b.id } : {}),
        ...(existingRecord?.id ? { moeId: existingRecord.id, tenantId } : {}),
        sellerRole: "BIDDER",
        isSelected: false,
        sellerName: resolveSellerName(b.bidderName),
        gemSellerId: b.gemSellerId || null,
        technicalStatus: b.technicalStatus || "QUALIFIED",
        disqualificationReason:
          b.technicalStatus === "DISQUALIFIED" ? b.disqualificationReason || null : null,
        quotedPrice: toNum(b.quotedPrice),
        isActive: true,
      });
    });
  }

  if (mode === "GEM" && values.sellerName) {
    const selectedSeller = {
      ...(existingRecord?.selectedSellerId ? { id: existingRecord.selectedSellerId } : {}),
      ...(existingRecord?.id ? { moeId: existingRecord.id, tenantId } : {}),
      sellerRole: "SELECTED",
      isSelected: true,
      sellerName: resolveSellerName(values.sellerName),
      gemSellerId: values.sellerGemId || null,
      gstin: values.sellerGstin || null,
      vendorAddress: values.sellerAddress || null,
      isActive: true,
    };
    if (ptype === "BID") {
      if (values.sellerPan) selectedSeller.pan = values.sellerPan;
      if (values.sellerMobile) selectedSeller.mobile = values.sellerMobile;
      if (values.sellerEmail) selectedSeller.email = values.sellerEmail;
    }
    sellers.push(selectedSeller);
  }

  // 3. Base common payload
  const moe = {
    ...(existingRecord?.id ? { id: existingRecord.id } : {}),
    ...(existingRecord?.applicationNumber
      ? { applicationNumber: existingRecord.applicationNumber }
      : {}),
    ...(existingRecord?.auditDetails ? { auditDetails: existingRecord.auditDetails } : {}),
    tenantId,
    actionPlanId: existingRecord?.actionPlanId || actionPlan.id || null,
    actionPlanNumber:
      existingRecord?.actionPlanNumber ||
      actionPlan.actionPlanNumber ||
      actionPlan.applicationNumber ||
      null,
    projectId: existingRecord?.projectId || project.projectId || project.id || null,
    componentId: existingRecord?.componentId || component.id || null,
    componentNumber:
      existingRecord?.componentNumber || component.componentNumber || component.id || null,
    financialYear: existingRecord?.financialYear || actionPlan.financialYear || null,
    scheme: existingRecord?.scheme || actionPlan.schemeCode || actionPlan.scheme || null,
    modeOfExecution: mode,
    ...(values.exceededAmountJustification
      ? { overageJustification: values.exceededAmountJustification }
      : {}),
    justification: values.justification || "",
    executionOfficer: values.executionOfficer || "",
    remarks: values.remarks || "",
    declarationAccepted: isDraft ? false : Boolean(values.declaration),
    isActive: true,
    sellers,
    documents,
    additionalDetails: {
      ...(existingRecord?.additionalDetails || {}),
      submissionSource: "WEB_UI",
      ...(ptype === "BID" ? { bidderCount: (values.bidders || []).length } : {}),
      ...(ptype === "BID" && values.isFreshBid === "NO"
        ? {
            scrapBid: {
              bidPublishDate: toEpoch(values.scrapBidPublishDate),
              bidOpeningDate: toEpoch(values.scrapBidOpeningDate),
              bidEndDate: toEpoch(values.scrapBidEndDate),
              bidValidityDays: toNum(values.scrapBidValidity),
            },
          }
        : {}),
      ...(ptype === "L1" ? { sellersComparedCount: (values.sellersCompared || []).length } : {}),
    },
  };

  // 4. GeM-specific fields
  if (mode === "GEM") {
    moe.procurementType = ptype;
    moe.estimatedValue = toNum(values.estimatedValue);

    if (ptype === "DP" || ptype === "L1") {
      const qty = toNum(values.qty) || 0;
      const unitPrice = toNum(values.unitPrice) || 0;
      const gstPercent = toNum(values.gst) || 0;
      const totalValue = Number((qty * unitPrice * (1 + gstPercent / 100)).toFixed(2));

      moe.gemCategory = values.gemCategory || null;
      if (values.gemCategory === "GOODS") {
        moe.productCategory = values.productCategory || null;
        moe.subCategory = values.subCategory || null;
      }
      moe.itemDescription = values.itemDescription || null;
      moe.quantity = qty;
      moe.unit = values.unit || null;
      moe.unitPrice = unitPrice;
      moe.gstPercent = gstPercent;
      moe.totalValue = totalValue;
      moe.gemOrderNumber = values.orderNo || null;
      moe.orderDate = toEpoch(values.orderDate);
    }

    if (ptype === "DP") {
      moe.gemarptsRef = values.arptsRef || null;
      moe.consigneeDetails = values.consignee || null;
      moe.deliveryDate = toEpoch(values.deliveryDate);
      moe.amountPaid = toNum(values.amountPaid);
    }

    if (ptype === "L1") {
      moe.l1Justification = values.l1FewerSellersJustification || null;
      moe.tieBreakRemark = values.tieBreakRemark || null;
    }

    if (ptype === "BID") {
      moe.isFreshBid = values.isFreshBid || null;
      if (values.isFreshBid === "NO") {
        moe.extensionRenewal = values.scrapBidExtension || null;
        moe.extendedPeriodDays =
          values.scrapBidExtension === "YES" ? toNum(values.scrapBidExtendedDays) : null;
        moe.scrapBidJustification = values.scrapBidJustification || null;
      } else {
        moe.extensionRenewal = null;
        moe.extendedPeriodDays = null;
        moe.scrapBidJustification = null;
      }
      moe.bidType = values.bidType || null;
      moe.gemBidNumber = values.bidNo || null;
      moe.scopeOfWork = values.scopeOfWork || null;
      moe.bidPublishDate = toEpoch(values.publishDate);
      moe.bidEndDate = toEpoch(values.endDate);
      moe.bidOpeningDate = toEpoch(values.openingDate);
      moe.preBidMeetingDate = toEpoch(values.preBidDate);
      moe.bidValidityDays = toNum(values.bidValidity);
      moe.emdApplicable =
        values.emdApplicable === "YES"
          ? "Yes"
          : values.emdApplicable === "NO"
          ? "No"
          : values.emdApplicable || null;
      moe.emdAmount = values.emdApplicable === "YES" ? toNum(values.emdAmount) : null;
      moe.gemContractNumber = values.gemContractNumber || null;
      moe.awardDate = toEpoch(values.awardDate);
      moe.awardedValue = toNum(values.awardedValue);
      moe.contractPeriodDays = toNum(values.contractPeriodDays);
      moe.performanceSecurityAmount = null;
      moe.performanceSecurityValidityDays =
        values.emdApplicable === "YES" ? toNum(values.performanceSecurityValidity) : null;
      moe.performanceSecurityInstrument = values.performanceSecurityInstrument || null;
      moe.fewBidsJustification = values.fewerBidsJustification || null;
      moe.tieBreakRemark = null;
      moe.l1Justification = null;
    }
  }

  return { ModeOfExecution: moe };
};

/**
 * Reverse-maps a ModeOfExecution API record back into FormBuilder initialValues
 * so existing drafts/records can be viewed or updated seamlessly.
 */
export const mapModeOfExecutionToFormValues = (record, baseValues = {}) => {
  if (!record) return baseValues;

  const sellers = Array.isArray(record.sellers) ? record.sellers : [];
  const selected = sellers.find((s) => s.sellerRole === "SELECTED" || s.isSelected);
  const compared = sellers.filter((s) => s.sellerRole === "COMPARED");
  const bidders = sellers.filter((s) => s.sellerRole === "BIDDER");

  const docMap = {};
  (record.documents || []).forEach((doc) => {
    const match = MOE_DOCUMENT_FIELDS.find((m) => m.documentType === doc.documentType);
    if (!match) return;
    const entry = {
      id: doc.id,
      fileStoreId: doc.fileStoreId,
      name: doc.fileName || doc.documentType,
      fileName: doc.fileName || doc.documentType,
      ...(doc.documentName ? { documentName: doc.documentName } : {}),
    };
    if (match.single) {
      docMap[match.field] = entry;
    } else {
      if (!docMap[match.field]) docMap[match.field] = [];
      docMap[match.field].push(entry);
    }
  });

  const emdNorm =
    String(record.emdApplicable || "").toUpperCase() === "YES"
      ? "YES"
      : String(record.emdApplicable || "").toUpperCase() === "NO"
      ? "NO"
      : "";

  return {
    ...baseValues,
    mode: record.modeOfExecution || "",
    exceededAmountJustification: record.overageJustification || "",
    justification: record.justification || "",
    executionOfficer: record.executionOfficer || "",
    remarks: record.remarks || "",
    declaration: Boolean(record.declarationAccepted),
    procurementType: record.procurementType || "",
    estimatedValue: record.estimatedValue != null ? String(record.estimatedValue) : "",
    gemCategory: record.gemCategory || "",
    productCategory: record.productCategory || "",
    subCategory: record.subCategory || "",
    itemDescription: record.itemDescription || "",
    qty: record.quantity != null ? String(record.quantity) : "",
    unit: record.unit || "",
    unitPrice: record.unitPrice != null ? String(record.unitPrice) : "",
    gst: record.gstPercent != null ? String(record.gstPercent) : "",
    arptsRef: record.gemarptsRef || "",
    orderNo: record.gemOrderNumber || "",
    orderDate: epochToIsoDate(record.orderDate),
    consignee: record.consigneeDetails || "",
    deliveryDate: epochToIsoDate(record.deliveryDate),
    amountPaid: record.amountPaid != null ? String(record.amountPaid) : "",
    dpConfirm: record.procurementType === "DP" ? Boolean(record.declarationAccepted) : false,
    l1FewerSellersJustification: record.l1Justification || "",
    tieBreakRemark: record.tieBreakRemark || "",
    sellersCompared: compared.map((s) => ({
      id: s.id,
      sellerName: s.sellerName || "",
      makeOem: s.make || "",
      unit: s.unit || "",
      unitPrice: s.unitPrice != null ? String(s.unitPrice) : "",
    })),
    isFreshBid: record.isFreshBid || "",
    scrapBidPublishDate: epochToIsoDate(record.additionalDetails?.scrapBid?.bidPublishDate),
    scrapBidOpeningDate: epochToIsoDate(record.additionalDetails?.scrapBid?.bidOpeningDate),
    scrapBidEndDate: epochToIsoDate(record.additionalDetails?.scrapBid?.bidEndDate),
    scrapBidValidity:
      record.additionalDetails?.scrapBid?.bidValidityDays != null
        ? String(record.additionalDetails.scrapBid.bidValidityDays)
        : "",
    scrapBidExtension: record.extensionRenewal || "",
    scrapBidExtendedDays:
      record.extendedPeriodDays != null ? String(record.extendedPeriodDays) : "",
    scrapBidJustification: record.scrapBidJustification || "",
    bidType: record.bidType || "",
    bidNo: record.gemBidNumber || "",
    scopeOfWork: record.scopeOfWork || "",
    publishDate: epochToIsoDate(record.bidPublishDate),
    endDate: epochToIsoDate(record.bidEndDate),
    openingDate: epochToIsoDate(record.bidOpeningDate),
    preBidDate: epochToIsoDate(record.preBidMeetingDate),
    bidValidity: record.bidValidityDays != null ? String(record.bidValidityDays) : "",
    emdApplicable: emdNorm,
    emdAmount: record.emdAmount != null ? String(record.emdAmount) : "",
    gemContractNumber: record.gemContractNumber || "",
    awardDate: epochToIsoDate(record.awardDate),
    awardedValue: record.awardedValue != null ? String(record.awardedValue) : "",
    contractPeriodDays:
      record.contractPeriodDays != null ? String(record.contractPeriodDays) : "",
    performanceSecurityAmount:
      record.performanceSecurityAmount != null ? String(record.performanceSecurityAmount) : "",
    performanceSecurityValidity:
      record.performanceSecurityValidityDays != null
        ? String(record.performanceSecurityValidityDays)
        : "",
    performanceSecurityInstrument: record.performanceSecurityInstrument || "",
    fewerBidsJustification: record.fewBidsJustification || "",
    bidders: bidders.map((b) => ({
      id: b.id,
      bidderName: b.sellerName || "",
      gemSellerId: b.gemSellerId || "",
      technicalStatus: b.technicalStatus || "QUALIFIED",
      disqualificationReason: b.disqualificationReason || "",
      quotedPrice: b.quotedPrice != null ? String(b.quotedPrice) : "",
    })),
    sellerName: selected?.sellerName || "",
    sellerGemId: selected?.gemSellerId || "",
    sellerGstin: selected?.gstin || "",
    sellerPan: selected?.pan || "",
    sellerMobile: selected?.mobile || "",
    sellerEmail: selected?.email || "",
    sellerAddress: selected?.vendorAddress || "",
    ...docMap,
  };
};

/**
 * Fetches all Mode of Execution dropdown masters and thresholds from MDMS
 * (WorksManagement + FinanceService + egf-master), falling back to local JSON
 * until all masters are seeded in MDMS.
 */
export const useModeOfExecutionMdms = (tenantId) => {
  const stateId =
    Digit?.ULBService?.getStateId?.() ||
    tenantId?.split?.(".")?.[0] ||
    "pg";

  return useQuery({
    queryKey: ["works", "moe", "mdms", stateId],
    staleTime: 60 * 60 * 1000,
    refetchOnWindowFocus: false,
    queryFn: async () => {
      let mdmsRes = {};
      try {
        const res = await Digit.MDMSService.call(stateId, {
          moduleDetails: [
            {
              moduleName: "WorksManagement",
              masterDetails: [
                { name: "ModeOfExecution" },
                { name: "ProcurementType" },
                { name: "GeMCategory" },
                { name: "UnitOfMeasurement" },
                { name: "PerformanceSecurityInstrument" },
                { name: "BidType" },
                { name: "BidderTechnicalStatus" },
                { name: "ExecutionOfficer" },
                { name: "ContractorSupplier" },
                { name: "ModeExecutionConfig" },
                { name: "ModeExecutionDocumentType" },
                { name: "Scheme" },
              ],
            },
            {
              moduleName: "FinanceService",
              masterDetails: [{ name: "Scheme" }],
            },
            {
              moduleName: "egf-master",
              masterDetails: [{ name: "FinancialYear" }],
            },
          ],
        });
        mdmsRes = res?.MdmsRes || {};
      } catch (err) {
        console.warn("Mode of Execution MDMS fetch failed, using fallback masters:", err);
      }

      const wm = mdmsRes?.WorksManagement || {};
      const fs = mdmsRes?.FinanceService || {};
      const egf = mdmsRes?.["egf-master"] || {};

      const allFY = Array.isArray(egf.FinancialYear) ? egf.FinancialYear : [];
      const worksFY = allFY.filter((r) => r?.active !== false && r?.module === "WorksManagement");
      const financialYears =
        worksFY.length > 0
          ? worksFY
          : pickActive(allFY, worksFallbackMasters.FinancialYear);

      const schemes = pickActive(
        wm.Scheme?.length ? wm.Scheme : fs.Scheme,
        worksFallbackMasters.Scheme
      );

      const configRow =
        (Array.isArray(wm.ModeExecutionConfig) && wm.ModeExecutionConfig[0]) ||
        fallbackMasters.ModeOfExecutionConfig[0];

      const gstRates =
        Array.isArray(configRow?.allowedGstPercentages) && configRow.allowedGstPercentages.length > 0
          ? configRow.allowedGstPercentages.map((p) => ({ code: String(p), name: `${p}%`, active: true }))
          : fallbackMasters.GstRates;

      const productCategories = [];
      (wm.GeMCategory || []).forEach((g) => {
        (g?.categories || []).forEach((c) => {
          if (c && c.active !== false) productCategories.push(c);
        });
      });

      return {
        modes: pickActive(wm.ModeOfExecution, fallbackMasters.ModeOfExecution),
        procurementTypes: pickActive(wm.ProcurementType, fallbackMasters.GemProcurementType),
        gemCategories: pickActive(wm.GeMCategory, fallbackMasters.GemCategory),
        productCategories:
          productCategories.length > 0 ? productCategories : fallbackMasters.GemProductCategory,
        units: pickActive(wm.UnitOfMeasurement, fallbackMasters.UnitOfMeasurement),
        gstRates,
        securityInstruments: pickActive(
          wm.PerformanceSecurityInstrument,
          fallbackMasters.SecurityInstrument
        ),
        bidTypes: pickActive(wm.BidType, fallbackMasters.BidType),
        bidderTechnicalStatuses: pickActive(wm.BidderTechnicalStatus, [
          { code: "QUALIFIED", name: "Qualified", active: true },
          { code: "DISQUALIFIED", name: "Disqualified", active: true },
        ]),
        executionOfficers: pickActive(wm.ExecutionOfficer, fallbackMasters.ExecutionOfficer),
        contractors: pickActive(wm.ContractorSupplier, fallbackMasters.ContractorMaster),
        schemes,
        financialYears,
        config: {
          dpLimit: Number(configRow?.directPurchaseLimit ?? configRow?.dpLimit) || 25000,
          l1Limit: Number(configRow?.l1PurchaseLimit ?? configRow?.l1Limit) || 500000,
          minSellers: Number(configRow?.minimumL1SellerCount ?? configRow?.minSellers) || 3,
          minBidDays: Number(configRow?.minimumBidPeriodDays ?? configRow?.minBidDays) || 21,
          allowBidAnyValue:
            (configRow?.bidAllowedAtAnyValue ?? configRow?.allowBidAnyValue) !== false,
          performanceSecurityMandatory: Boolean(
            configRow?.performanceSecurityRequired ?? configRow?.performanceSecurityMandatory
          ),
          maxFileSizeMB: Number(configRow?.maximumDocumentSizeMb ?? configRow?.maxFileSizeMB) || 50,
          maxFilesPerDoc: Number(configRow?.maximumDocuments ?? configRow?.maxFilesPerDoc) || 5,
        },
        documentTypes: pickActive(wm.ModeExecutionDocumentType, fallbackMasters.GemDocumentType),
      };
    },
  });
};

/**
 * Fetches Approved Action Plans for Mode of Execution Search.
 * Uses /works-management-service/action-plan/v1/_search.
 */
export const useApprovedActionPlans = (tenantId) => {
  return useQuery({
    queryKey: ["works", "moe", "approved-action-plans", tenantId],
    enabled: Boolean(tenantId),
    queryFn: async () => {
      const res = await Digit.WorksService.searchActionPlan({
        tenantId,
        filters: {
          status: "APPROVED",
          limit: 100,
          offset: 0,
          sortBy: "createdTime",
          sortOrder: "DESC",
        },
      });
      const list =
        res?.ActionPlans ||
        res?.actionPlans ||
        (Array.isArray(res) ? res : []);
      return list;
    },
  });
};

/**
 * Fetches a single Action Plan by actionPlanNumbers via
 * POST /works-management-service/action-plan/v1/_search?tenantId=...&actionPlanNumbers=...
 */
export const useActionPlanByNumber = (tenantId, actionPlanNumber) => {
  const trimmed = String(actionPlanNumber || "").trim();
  return useQuery({
    queryKey: ["works", "moe", "action-plan-by-number", tenantId, trimmed],
    enabled: Boolean(tenantId && trimmed),
    queryFn: async () => {
      const res = await Digit.WorksService.searchActionPlan({
        tenantId,
        filters: {
          actionPlanNumbers: trimmed,
        },
      });
      return (
        res?.ActionPlans?.[0] ||
        res?.actionPlans?.[0] ||
        res?.ActionPlan ||
        res?.actionPlan ||
        (Array.isArray(res) ? res[0] : null)
      );
    },
  });
};

/**
 * Searches existing Mode of Execution records via
 * POST /works-management-service/mode-of-execution/v1/_search
 */
export const useSearchModeOfExecution = (tenantId, filters = {}, options = {}) => {
  return useQuery({
    queryKey: ["works", "moe", "search", tenantId, filters],
    enabled: Boolean(tenantId) && (options.enabled !== false),
    staleTime: 5 * 60 * 1000,
    refetchOnWindowFocus: false,
    queryFn: async () => {
      const res = await Digit.WorksService.searchModeOfExecution({
        tenantId,
        filters,
      });
      return (
        res?.ModeOfExecutions ||
        res?.modeOfExecutions ||
        (res?.ModeOfExecution ? [res.ModeOfExecution] : [])
      );
    },
  });
};

const extractRecord = (res) =>
  res?.ModeOfExecution ||
  res?.modeOfExecution ||
  res?.ModeOfExecutions?.[0] ||
  res?.modeOfExecutions?.[0] ||
  res;

/**
 * Saves Mode of Execution as Draft (declarationAccepted: false).
 * Calls _create if no existing record ID, or _update if updating an existing record.
 */
export const useSaveModeOfExecutionDraft = () => {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: async (params) => {
      const payload = await buildModeOfExecutionPayload({ ...params, isDraft: true });
      const res = params.existingRecord?.id
        ? await Digit.WorksService.updateModeOfExecution(payload, params.tenantId)
        : await Digit.WorksService.createModeOfExecution(payload, params.tenantId);
      return extractRecord(res);
    },
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ["works", "moe"] });
    },
  });
};

/**
 * Submits Mode of Execution (declarationAccepted: true).
 * Calls _create if no existing record ID, or _update if updating an existing record.
 */
export const useSubmitModeOfExecution = () => {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: async (params) => {
      const payload = await buildModeOfExecutionPayload({ ...params, isDraft: false });
      const res = params.existingRecord?.id
        ? await Digit.WorksService.updateModeOfExecution(payload, params.tenantId)
        : await Digit.WorksService.createModeOfExecution(payload, params.tenantId);
      return extractRecord(res);
    },
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ["works", "moe"] });
    },
  });
};
