import {
  VENDOR_BANKS_MAP,
  VENDOR_GST_REGEX,
  VENDOR_REG_RULES,
  VENDOR_STATES_MAP,
  getEffectiveVendor,
  isCorpEntity,
} from "../../../../libraries/src/hooks/works/useVendorMaster";

const normalizeName = (s) => String(s || "").toLowerCase().replace(/[^a-z0-9]/g, "");

/**
 * Cross-field & business-rule validation for Vendor Master (VC01–VC12).
 * Matches the FormBuilder `validate(cleanValues, { hasFieldErrors, t })` contract.
 */
export function makeValidateVendorMaster({ existingVendors = [], selfCode = null }) {
  return async function validateVendorMaster(values) {
    const errors = {};
    const warnings = {};

    const clean = (k) => String(values?.[k] ?? "").trim();
    const upper = (k) => clean(k).toUpperCase();

    const code = upper("code");
    const name = clean("name");
    const etype = clean("etype");
    const status = clean("status");
    const mobile = clean("mobile");
    const email = clean("email");
    const fax = clean("fax");
    const url = clean("url");
    const gstin = upper("gstin");
    const pan = upper("pan");
    const gstState = clean("gstState");
    const epf = upper("epf");
    const esi = upper("esi");
    const bankName = clean("bankName");
    const ifsc = upper("ifsc");
    const acc = clean("acc");
    const blReason = clean("blReason");
    const blOrder = clean("blOrder");

    // PIN codes (VC02)
    ["corrPin", "permPin"].forEach((k) => {
      const pin = clean(k);
      if (pin && !/^[1-9]\d{5}$/.test(pin)) {
        errors[k] = "VC02 · PIN Code must be 6 digits and cannot start with 0";
      }
    });

    // Registration identifier by Type (VC01 / VC02)
    if (etype && etype !== "Individual") {
      const regKey = etype === "Firm" ? "regFirm" : etype === "Company" ? "regCompany" : "regLlp";
      const regVal = upper(regKey);
      const rule = VENDOR_REG_RULES[etype];
      if (!regVal) {
        errors[regKey] = `VC01 · ${rule.short} is mandatory`;
      } else if (!rule.regex.test(regVal)) {
        errors[regKey] = rule.error;
      }
    }

    // Formats (VC02)
    if (code && !/^[A-Z0-9\-_\/]+$/.test(code)) {
      errors.code = "VC02 · Code allows letters, digits, - _ / only";
    }
    if (mobile && !/^[6-9]\d{9}$/.test(mobile)) {
      errors.mobile = "VC02 · Mobile must be 10 digits starting with 6–9";
    }
    if (email && !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) {
      errors.email = "VC02 · Enter a valid email address";
    }
    if (fax) {
      const digits = fax.replace(/\D/g, "");
      if (!/^\+?\d[\d\s\-]*\d$/.test(fax) || digits.length < 6 || digits.length > 15) {
        errors.fax = "VC02 · Fax must have 6–15 digits (digits, space, hyphen, leading + allowed)";
      }
    }
    if (
      url &&
      isCorpEntity(etype) &&
      !/^(https?:\/\/)?([a-z0-9]([a-z0-9\-]*[a-z0-9])?\.)+[a-z]{2,}(:\d+)?(\/\S*)?$/i.test(url)
    ) {
      errors.url = "VC02 · Enter a valid website, e.g. https://www.example.com";
    }
    if (gstin && !VENDOR_GST_REGEX.test(gstin)) {
      errors.gstin = "VC02 · GST/TIN must be 15 characters in GSTIN format";
    }
    if (pan && !/^[A-Z]{5}\d{4}[A-Z]$/.test(pan)) {
      errors.pan = "VC02 · PAN must match pattern AAAAA9999A";
    }
    if (ifsc && !/^[A-Z]{4}0[A-Z0-9]{6}$/.test(ifsc)) {
      errors.ifsc = "VC02 · IFSC must be 4 letters, 0, then 6 alphanumerics";
    }
    if (acc && !/^\d{9,18}$/.test(acc)) {
      errors.acc = "VC02 · Account number must be 9–18 digits";
    }
    if (epf && !/^[A-Z0-9\/\-]{5,30}$/.test(epf)) {
      errors.epf = "VC02 · EPF number does not match the configured format";
    }
    if (esi && !/^\d{10,17}$/.test(esi)) {
      errors.esi = "VC02 · ESI number does not match the configured format";
    }

    // Cross-field statutory & bank checks (VC03 / VC02)
    if (!errors.gstin && gstin && gstState && VENDOR_STATES_MAP[gstState] && gstin.slice(0, 2) !== VENDOR_STATES_MAP[gstState]) {
      errors.gstState = `VC03 · GSTIN starts with ${gstin.slice(0, 2)} but ${gstState} is code ${VENDOR_STATES_MAP[gstState]}`;
    }
    if (!errors.gstin && !errors.pan && gstin && pan && gstin.slice(2, 12) !== pan) {
      errors.pan = `VC03 · PAN must equal the PAN inside the GSTIN (${gstin.slice(2, 12)})`;
    }
    if (!errors.ifsc && ifsc && bankName && VENDOR_BANKS_MAP[bankName] && ifsc.slice(0, 4) !== VENDOR_BANKS_MAP[bankName]) {
      errors.ifsc = "VC02 · IFSC does not match the selected bank";
    }

    // Blacklist fields (VC07)
    if (status === "Blacklisted/Debarred") {
      if (!blReason) errors.blReason = "VC07 · Reason is required for Blacklisted/Debarred";
      if (!blOrder) errors.blOrder = "VC07 · Order reference is required";
    }

    // Duplicate checks (VC05 / VC06)
    const others = (existingVendors || []).filter(
      (v) => !selfCode || String(v.code).toLowerCase() !== String(selfCode).toLowerCase()
    );
    if (code && others.some((v) => String(v.code).toLowerCase() === code.toLowerCase())) {
      errors.code = "VC05 · Vendor Code already exists";
    }

    const actives = others.filter((v) => getEffectiveVendor(v).status === "Active" && v.approval !== "Rejected");
    if (gstin && !errors.gstin && actives.some((v) => getEffectiveVendor(v).gstin === gstin)) {
      errors.gstin = "VC06 · An Active vendor already uses this GST/TIN";
    }
    if (pan && !errors.pan && actives.some((v) => getEffectiveVendor(v).pan === pan)) {
      errors.pan = "VC06 · An Active vendor already uses this PAN";
    }

    // Soft warnings (VC06)
    if (acc && others.some((v) => getEffectiveVendor(v).acc === acc)) {
      warnings.acc = "VC06 · Same Bank Account Number exists on another vendor.";
    }
    if (
      name &&
      mobile &&
      others.some((v) => {
        const eff = getEffectiveVendor(v);
        return normalizeName(eff.name) === normalizeName(name) && eff.mobile === mobile;
      })
    ) {
      warnings.mobile = "VC06 · Same Name and Mobile Number exist on another vendor.";
    }

    return { errors, warnings };
  };
}
