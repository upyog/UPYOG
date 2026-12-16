import { useQuery, useQueryClient } from "@tanstack/react-query";

const formatCurrency = (amt) => {
  if (amt == null || amt === "" || Number.isNaN(Number(amt))) return "NA";
  return Number(amt).toLocaleString("en-IN", {
    style: "currency",
    currency: "INR",
    maximumFractionDigits: 2,
  });
};

const formatDate = (val) => {
  if (!val) return "NA";
  const d = new Date(val);
  if (Number.isNaN(d.getTime())) return String(val);
  return d.toLocaleDateString("en-IN", {
    day: "2-digit",
    month: "short",
    year: "numeric",
  });
};

const humanizeCode = (val) => {
  if (!val) return "NA";
  const map = {
    DP: "Direct Purchase",
    DIRECT_PURCHASE: "Direct Purchase",
    L1: "L1 Purchase",
    L1_PURCHASE: "L1 Purchase",
    BID: "Bid",
    GEM: "Government e-Marketplace (GeM)",
  };
  if (map[val]) return map[val];
  return String(val)
    .replace(/_/g, " ")
    .replace(/\b\w/g, (c) => c.toUpperCase());
};

export const transformModeOfExecutionToDetails = (moe) => {
  if (!moe) return null;

  const sellers = Array.isArray(moe.sellers) ? moe.sellers : [];
  const selectedSeller = sellers.find((s) => s.sellerRole === "SELECTED" || s.isSelected);
  const comparedSellers = sellers.filter((s) => s.sellerRole === "COMPARED");
  const bidders = sellers.filter((s) => s.sellerRole === "BIDDER");

  const ptype = moe.procurementType || "";
  const isDpOrL1 = ptype === "DP" || ptype === "DIRECT_PURCHASE" || ptype === "L1" || ptype === "L1_PURCHASE";
  const isBid = ptype === "BID";

  const sections = [
    // 1. Mode of Execution & Component Details
    {
      title: "Mode of Execution & Component Details",
      asSectionHeader: true,
      values: [
        { title: "MOE Application Number", value: moe.applicationNumber || "NA" },
        { title: "Action Plan Number", value: moe.actionPlanNumber || "NA" },
        { title: "Project ID", value: moe.projectId || "NA" },
        { title: "Component Number", value: moe.componentNumber || "NA" },
        { title: "Financial Year", value: moe.financialYear || "NA" },
        { title: "Scheme", value: humanizeCode(moe.scheme) },
        { title: "Mode of Execution", value: humanizeCode(moe.modeOfExecution) },
        { title: "Execution Officer", value: humanizeCode(moe.executionOfficer) },
        { title: "Justification", value: moe.justification || "NA" },
        ...(moe.overageJustification
          ? [{ title: "Overage Justification", value: moe.overageJustification }]
          : []),
        ...(moe.remarks ? [{ title: "Remarks", value: moe.remarks }] : []),
        {
          title: "Declaration Accepted",
          value: moe.declarationAccepted ? "CS_COMMON_YES" : "CS_COMMON_NO",
        },
      ],
    },
  ];

  // 2. GeM / Procurement Details
  if (ptype || moe.estimatedValue != null) {
    const gemValues = [
      { title: "Procurement Type", value: humanizeCode(ptype) },
      { title: "Estimated Value", value: formatCurrency(moe.estimatedValue) },
    ];

    if (isDpOrL1) {
      gemValues.push(
        { title: "GeM Category", value: humanizeCode(moe.gemCategory) },
        { title: "Product Category", value: humanizeCode(moe.productCategory) },
        { title: "Sub Category", value: humanizeCode(moe.subCategory) },
        { title: "Item Description", value: moe.itemDescription || "NA" },
        { title: "Quantity", value: moe.quantity != null ? String(moe.quantity) : "NA" },
        { title: "Unit", value: moe.unit || "NA" },
        { title: "Unit Price", value: formatCurrency(moe.unitPrice) },
        { title: "GST (%)", value: moe.gstPercent != null ? `${moe.gstPercent}%` : "NA" },
        { title: "Total Value", value: formatCurrency(moe.totalValue) },
        { title: "GeM ARPTS Reference", value: moe.gemarptsRef || "NA" },
        { title: "GeM Order Number", value: moe.gemOrderNumber || "NA" },
        { title: "Order Date", value: formatDate(moe.orderDate) },
        { title: "Consignee Details", value: moe.consigneeDetails || "NA" },
        { title: "Delivery Date", value: formatDate(moe.deliveryDate) },
        { title: "Amount Paid", value: formatCurrency(moe.amountPaid) }
      );
      if (moe.l1Justification) {
        gemValues.push({ title: "Fewer Sellers Justification", value: moe.l1Justification });
      }
      if (moe.tieBreakRemark) {
        gemValues.push({ title: "Tie-Break Remark", value: moe.tieBreakRemark });
      }
    }

    if (isBid) {
      if (moe.isFreshBid) {
        gemValues.push({ title: "Fresh Bid", value: moe.isFreshBid });
      }
      gemValues.push(
        { title: "Bid Type", value: humanizeCode(moe.bidType) },
        { title: "GeM Bid Number", value: moe.gemBidNumber || "NA" },
        { title: "Scope of Work", value: moe.scopeOfWork || "NA" },
        { title: "Bid Publish Date", value: formatDate(moe.bidPublishDate) },
        { title: "Bid End Date", value: formatDate(moe.bidEndDate) },
        { title: "Bid Opening Date", value: formatDate(moe.bidOpeningDate) },
        ...(moe.preBidMeetingDate
          ? [{ title: "Pre-Bid Meeting Date", value: formatDate(moe.preBidMeetingDate) }]
          : []),
        {
          title: "Bid Validity (Days)",
          value: moe.bidValidityDays != null ? String(moe.bidValidityDays) : "NA",
        },
        { title: "EMD Applicable", value: moe.emdApplicable || "NA" },
        ...(moe.emdAmount != null
          ? [{ title: "EMD Amount", value: formatCurrency(moe.emdAmount) }]
          : []),
        { title: "GeM Contract Number", value: moe.gemContractNumber || "NA" },
        { title: "Award Date", value: formatDate(moe.awardDate) },
        { title: "Awarded Value", value: formatCurrency(moe.awardedValue) },
        {
          title: "Contract Period (Days)",
          value: moe.contractPeriodDays != null ? String(moe.contractPeriodDays) : "NA",
        },
        ...(moe.performanceSecurityAmount != null
          ? [
              {
                title: "Performance Security Amount",
                value: formatCurrency(moe.performanceSecurityAmount),
              },
            ]
          : []),
        ...(moe.performanceSecurityValidityDays != null
          ? [
              {
                title: "EMD Validity (Days)",
                value: String(moe.performanceSecurityValidityDays),
              },
            ]
          : []),
        ...(moe.performanceSecurityInstrument
          ? [
              {
                title: "Performance Security Instrument",
                value: humanizeCode(moe.performanceSecurityInstrument),
              },
            ]
          : []),
        ...(moe.fewBidsJustification
          ? [{ title: "Fewer Bids Justification", value: moe.fewBidsJustification }]
          : [])
      );
    }

    sections.push({
      title: "Procurement / GeM Details",
      asSectionHeader: true,
      values: gemValues,
    });
  }

  // 2b. Scrap Bid Details (when isFreshBid === "NO")
  if (isBid && String(moe.isFreshBid || "").toUpperCase() === "NO") {
    const scrap = moe.additionalDetails?.scrapBid || {};
    sections.push({
      title: "Scrap Bid Details",
      asSectionHeader: true,
      values: [
        { title: "Scrap Bid Publish Date", value: formatDate(scrap.bidPublishDate) },
        { title: "Scrap Bid Opening Date", value: formatDate(scrap.bidOpeningDate) },
        { title: "Scrap Bid End Date", value: formatDate(scrap.bidEndDate) },
        {
          title: "Scrap Bid Validity (Days)",
          value: scrap.bidValidityDays != null ? String(scrap.bidValidityDays) : "NA",
        },
        { title: "Extension / Renewal", value: moe.extensionRenewal || "NA" },
        ...(moe.extendedPeriodDays != null
          ? [{ title: "Extended Period (Days)", value: String(moe.extendedPeriodDays) }]
          : []),
        { title: "Scrap Bid Justification", value: moe.scrapBidJustification || "NA" },
      ],
    });
  }

  // 3. Selected Seller / Vendor Details
  if (selectedSeller) {
    sections.push({
      title: "Selected Seller / Vendor Details",
      asSectionHeader: true,
      values: [
        { title: "Seller Name", value: selectedSeller.sellerName || "NA" },
        { title: "GeM Seller ID", value: selectedSeller.gemSellerId || "NA" },
        { title: "GSTIN", value: selectedSeller.gstin || "NA" },
        ...(selectedSeller.pan ? [{ title: "PAN", value: selectedSeller.pan }] : []),
        ...(selectedSeller.mobile ? [{ title: "Mobile Number", value: selectedSeller.mobile }] : []),
        ...(selectedSeller.email ? [{ title: "Email", value: selectedSeller.email }] : []),
        { title: "Vendor Address", value: selectedSeller.vendorAddress || "NA" },
      ],
    });
  }

  // 4a. Compared Sellers Table (L1)
  if (comparedSellers.length > 0) {
    sections.push({
      title: "Sellers Compared",
      asSectionHeader: true,
      isTable: true,
      headers: ["Seller Name", "Make / OEM", "Unit", "Unit Price"],
      tableRows: comparedSellers.map((s) => [
        s.sellerName || "NA",
        s.make || "NA",
        s.unit || "NA",
        formatCurrency(s.unitPrice),
      ]),
    });
  }

  // 4b. Bidders Table (BID)
  if (bidders.length > 0) {
    sections.push({
      title: "Participating Bidders",
      asSectionHeader: true,
      isTable: true,
      headers: [
        "Bidder Name",
        "GeM Seller ID",
        "Technical Status",
        "Disqualification Reason",
        "Quoted Price",
      ],
      tableRows: bidders.map((b) => [
        b.sellerName || "NA",
        b.gemSellerId || "NA",
        humanizeCode(b.technicalStatus),
        b.disqualificationReason || "NA",
        formatCurrency(b.quotedPrice),
      ]),
    });
  }

  // 5. Uploaded Documents
  const docs = (moe.documents || [])
    .filter((doc) => doc?.fileStoreId)
    .map((doc) => ({
      title: doc.documentName
        ? `${humanizeCode(doc.documentType)} (${doc.documentName})`
        : humanizeCode(doc.documentType),
      documentType: doc.documentType || "DOCUMENT",
      documentUid: doc.id || doc.fileStoreId,
      fileStoreId: doc.fileStoreId,
      tenantId: doc.tenantId || moe.tenantId,
    }));

  if (docs.length > 0) {
    sections.push({
      title: "Uploaded Documents",
      additionalDetails: {
        documents: [
          {
            title: "Documents",
            BS: "WORKS",
            values: docs,
          },
        ],
      },
    });
  }

  return {
    applicationData: moe,
    applicationDetails: sections,
    tenantId: moe.tenantId,
  };
};

export const useModeOfExecutionDetails = ({
  tenantId,
  componentNumber,
  projectId,
  initialRecord = null,
  config = {},
}) => {
  const queryClient = useQueryClient();

  const query = useQuery({
    queryKey: ["works", "mode-of-execution", "details", tenantId, componentNumber, projectId],
    enabled: Boolean(tenantId && componentNumber),
    refetchOnWindowFocus: false,
    initialData: initialRecord ? transformModeOfExecutionToDetails(initialRecord) : undefined,
    queryFn: async () => {
      const res = await Digit.WorksService.searchModeOfExecution({
        tenantId,
        filters: {
          componentNumbers: componentNumber,
          withChildren: true,
          ...(projectId ? { projectIds: projectId } : {}),
        },
      });
      const list =
        res?.ModeOfExecutions ||
        res?.modeOfExecutions ||
        (res?.ModeOfExecution ? [res.ModeOfExecution] : []);
      const record = list[0] || initialRecord || null;
      return transformModeOfExecutionToDetails(record);
    },
    ...config,
  });

  return {
    ...query,
    revalidate: () =>
      queryClient.invalidateQueries({
        queryKey: ["works", "mode-of-execution", "details", tenantId, componentNumber, projectId],
      }),
  };
};
