import { toPaise, formatINR, todayInIndia } from "../components/form-builder/formEngine";

const addDaysISO = (dateStr, days) => {
  if (!dateStr) return "";
  const d = new Date(dateStr);
  if (Number.isNaN(d.getTime())) return "";
  d.setDate(d.getDate() + days);
  return d.toISOString().slice(0, 10);
};

/**
 * Cross-field business validation for Mode of Execution — same contract as validateActionPlan.
 */
export function makeValidateModeOfExecution({ cfg, planStart, planEnd }) {
  const dpLimit = Number(cfg?.dpLimit) || 25000;
  const l1Limit = Number(cfg?.l1Limit) || 500000;
  const minSellers = Number(cfg?.minSellers) || 3;
  const minBidDays = Number(cfg?.minBidDays) || 21;
  const allowBidAnyValue = cfg?.allowBidAnyValue !== false;
  const psMandatory = Boolean(cfg?.performanceSecurityMandatory);

  return async function validateModeOfExecution(values) {
    const errors = {};
    const warnings = {};

    if (values.mode !== "GEM") {
      return { errors, warnings };
    }

    const ptype = values.procurementType;
    const approvedPaise = toPaise(values.approvedAmount) || 0;
    const estPaise = toPaise(values.estimatedValue) || 0;
    const estRupees = estPaise / 100;

    if (estPaise === 0 && values.estimatedValue !== undefined && values.estimatedValue !== "") {
      errors.estimatedValue = "Estimated Procurement Value must be greater than zero.";
    } else if (estRupees > 0) {
      if (approvedPaise > 0 && estPaise > approvedPaise) {
        if (ptype === "DP") {
          errors.estimatedValue = `Direct Purchase cannot exceed the Approved Component Amount (${formatINR(approvedPaise)}).`;
        } else if (ptype === "L1" || ptype === "BID") {
          if (!String(values.exceededAmountJustification || "").trim()) {
            errors.exceededAmountJustification =
              `Estimated amount exceeds Approved Amount (${formatINR(approvedPaise)}). Justification is mandatory.`;
          }
          const exDocs = values.exceededAmountDoc;
          if (!Array.isArray(exDocs) || exDocs.length === 0) {
            errors.exceededAmountDoc =
              "Supporting document upload is mandatory when Estimated Amount exceeds Approved Amount.";
          }
        }
      }
      if (ptype === "DP" && estRupees > dpLimit) {
        errors.estimatedValue = `Direct Purchase is allowed only up to ₹${dpLimit.toLocaleString("en-IN")}.`;
      } else if (ptype === "L1" && (estRupees <= dpLimit || estRupees > l1Limit)) {
        errors.estimatedValue = `L1 Purchase is allowed only above ₹${dpLimit.toLocaleString("en-IN")} and up to ₹${l1Limit.toLocaleString("en-IN")}.`;
      } else if (ptype === "BID" && estRupees <= l1Limit && !allowBidAnyValue) {
        errors.estimatedValue = `Bid is allowed only above ₹${l1Limit.toLocaleString("en-IN")}.`;
      }
    }

    // Total value (Qty * Unit Price * (1 + GST/100))
    if (ptype === "DP" || ptype === "L1") {
      const q = Number(values.qty) || 0;
      const up = parseFloat(values.unitPrice) || 0;
      const gst = parseFloat(values.gst) || 0;
      const total = q * up * (1 + gst / 100);

      if (ptype === "DP") {
        if (total > dpLimit) {
          errors.unitPrice = `Total value (₹${total.toLocaleString("en-IN")}) exceeds Direct Purchase limit (₹${dpLimit.toLocaleString("en-IN")}).`;
        } else if (approvedPaise > 0 && total * 100 > approvedPaise) {
          errors.unitPrice = "Total value exceeds Approved Component Amount.";
        }

        if (values.deliveryDate && planStart && planEnd) {
          if (values.deliveryDate < planStart || values.deliveryDate > planEnd) {
            errors.deliveryDate = `Delivery date must be within the Action Plan period (${planStart} to ${planEnd}).`;
          }
        }

        const paid = parseFloat(values.amountPaid) || 0;
        const cap = approvedPaise > 0 ? Math.min(dpLimit, approvedPaise / 100) : dpLimit;
        if (paid > 0 && paid >= cap) {
          errors.amountPaid = `Amount Paid must be less than ₹${cap.toLocaleString("en-IN")}.`;
        }
      }

      if (ptype === "L1") {
        if (total > 0 && (total <= dpLimit || total > l1Limit)) {
          errors.unitPrice = `Total order value must be above ₹${dpLimit.toLocaleString("en-IN")} and up to ₹${l1Limit.toLocaleString("en-IN")}.`;
        }

        const sellers = values.sellersCompared || [];
        const seenSellers = new Set();
        const prices = [];

        sellers.forEach((s, idx) => {
          if (s.sellerName) {
            if (seenSellers.has(s.sellerName)) {
              errors[`sellersCompared.${idx}.sellerName`] = "Duplicate seller – sellers compared must be unique.";
            }
            seenSellers.add(s.sellerName);
          }
          const p = parseFloat(s.unitPrice) || 0;
          if (s.sellerName && p > 0) prices.push(p);
        });

        if (sellers.length < minSellers && !String(values.l1FewerSellersJustification || "").trim()) {
          errors.l1FewerSellersJustification = `Fewer than ${minSellers} sellers – justification is mandatory.`;
        }

        if (prices.length > 1) {
          const minP = Math.min(...prices);
          const tiedCount = prices.filter((p) => p === minP).length;
          if (tiedCount > 1 && !String(values.tieBreakRemark || "").trim()) {
            errors.tieBreakRemark = "Equal lowest prices detected – tie-break remark is mandatory.";
          }
        }
      }
    }

    if (ptype === "BID" && values.isFreshBid === "NO") {
      if (values.scrapBidPublishDate && values.scrapBidPublishDate > todayInIndia()) {
        errors.scrapBidPublishDate = "Bid Publish Date cannot be in the future.";
      }
      if (values.scrapBidPublishDate && values.scrapBidEndDate && values.scrapBidPublishDate >= values.scrapBidEndDate) {
        if (!errors.scrapBidPublishDate) {
          errors.scrapBidPublishDate = "Bid Start/Publish Date must be before Bid End Date.";
        }
        errors.scrapBidEndDate = "Bid End Date must be after Bid Start/Publish Date.";
      }
      if (
        values.scrapBidPublishDate &&
        values.scrapBidOpeningDate &&
        values.scrapBidOpeningDate < values.scrapBidPublishDate
      ) {
        errors.scrapBidOpeningDate = "Bid Opening Date cannot be before Bid Publish Date.";
      } else if (
        values.scrapBidEndDate &&
        values.scrapBidOpeningDate &&
        values.scrapBidOpeningDate >= values.scrapBidEndDate
      ) {
        errors.scrapBidOpeningDate = "Bid Opening Date must be before Bid End Date.";
      }
      if (values.scrapBidExtension === "YES" && !(Number(values.scrapBidExtendedDays) > 0)) {
        errors.scrapBidExtendedDays = "Extended Period (No. of Days) is mandatory when Extension/Renewal is Yes.";
      }
    }

    if (ptype === "BID" && values.isFreshBid) {
      if (values.publishDate && values.publishDate > todayInIndia()) {
        errors.publishDate = "Bid Publish Date cannot be in the future.";
      }
      if (values.publishDate && values.endDate) {
        if (values.publishDate >= values.endDate) {
          if (!errors.publishDate) {
            errors.publishDate = "Bid Start/Publish Date must be before Bid End Date.";
          }
          errors.endDate = "Bid End Date must be after Bid Start/Publish Date.";
        } else {
          const minEnd = addDaysISO(values.publishDate, minBidDays);
          if (values.endDate < minEnd) {
            errors.endDate = `Bid End Date must be at least ${minBidDays} days after Publish Date (on or after ${minEnd}).`;
          }
        }
      }
      if (values.publishDate && values.openingDate && values.openingDate < values.publishDate) {
        errors.openingDate = "Bid Opening Date cannot be before Bid Publish Date.";
      } else if (values.endDate && values.openingDate && values.openingDate >= values.endDate) {
        errors.openingDate = "Bid Opening Date must be before Bid End Date.";
      }
      if (values.endDate && values.awardDate && values.awardDate <= values.endDate) {
        errors.awardDate = "Award Date must be after Bid End Date.";
      }
      if (values.preBidDate) {
        if (values.publishDate && values.preBidDate <= values.publishDate) {
          errors.preBidDate = "Pre-Bid Meeting Date must be after Bid Publish Date.";
        } else if (values.endDate && values.preBidDate >= values.endDate) {
          errors.preBidDate = "Pre-Bid Meeting Date must be before Bid End Date.";
        }
      }

      const bidders = values.bidders || [];
      const seenBidders = new Set();
      bidders.forEach((b, idx) => {
        const key = String(b?.bidderName || "").trim().toLowerCase();
        if (key) {
          if (seenBidders.has(key)) {
            errors[`bidders.${idx}.bidderName`] = "Duplicate bidder – each bidder can only be entered once.";
          }
          seenBidders.add(key);
        }
      });
      const hasQualified = bidders.some(
        (b) => b.bidderName && b.technicalStatus === "QUALIFIED" && parseFloat(b.quotedPrice) > 0
      );
      if (!hasQualified) {
        errors.bidders = "At least 1 technically qualified bidder with a valid price is required.";
      }
      if (bidders.length < 3 && !String(values.fewerBidsJustification || "").trim()) {
        errors.fewerBidsJustification = "Fewer than 3 bids – a justification note is mandatory.";
      }
      if (psMandatory && !(parseFloat(values.performanceSecurityAmount) > 0)) {
        errors.performanceSecurityAmount = "Performance Security is mandatory as per configuration.";
      }
      const bidValDays = Number(values.bidValidity);
      const emdValDays = Number(values.performanceSecurityValidity);
      if (
        values.bidValidity !== undefined &&
        values.bidValidity !== "" &&
        values.performanceSecurityValidity !== undefined &&
        values.performanceSecurityValidity !== "" &&
        !Number.isNaN(bidValDays) &&
        !Number.isNaN(emdValDays)
      ) {
        const minEmdValidity = bidValDays + 45;
        if (emdValDays < minEmdValidity) {
          errors.performanceSecurityValidity = `EMD Validity (Days) must be at least ${minEmdValidity} days (Bid Validity ${bidValDays} + 45 days).`;
        }
      }
      if (values.sellerPan && !/^[A-Z]{5}\d{4}[A-Z]$/.test(String(values.sellerPan).trim())) {
        errors.sellerPan = "Enter a valid 10-character PAN in uppercase (e.g. ABCDE1234F).";
      }
    }

    return { errors, warnings };
  };
}
