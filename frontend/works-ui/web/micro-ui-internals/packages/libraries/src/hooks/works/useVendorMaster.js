import { useCallback, useEffect, useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import vendorMasters from "./masters/vendorMasterMasters.json";

const STORAGE_PREFIX = "WORKS_VENDOR_MASTER_V1_";
const SESSION_ROLE_KEY = "WORKS_VM_DEV_ROLE";
const SESSION_MODE_KEY = "WORKS_VM_DEV_MODE";
const CTX_EVENT = "works-vendor-master-ctx-change";

export const VENDOR_SENSITIVE_FIELDS = ["gstin", "pan", "ifsc", "acc", "bankName"];

export const VENDOR_GST_REGEX = /^\d{2}[A-Z]{5}\d{4}[A-Z][1-9A-Z]Z[0-9A-Z]$/;

export const VENDOR_STATES_MAP = Object.fromEntries(
  (vendorMasters.States || []).map((s) => [s.code, s.gstCode])
);

export const VENDOR_GST_CODE_TO_STATE = Object.fromEntries(
  (vendorMasters.States || []).map((s) => [s.gstCode, s.code])
);

export const VENDOR_BANKS_MAP = Object.fromEntries(
  (vendorMasters.Banks || []).map((b) => [b.code, b.ifscPrefix])
);

export const VENDOR_REG_RULES = {
  Firm: {
    short: "Registration No",
    label: "Registration No",
    hint: "Firm registration / licence number – alphanumeric, max 21 characters",
    max: 21,
    placeholder: "",
    regex: /^[A-Z0-9\-\/]{1,21}$/,
    error: "VC02 · Registration No must be alphanumeric, up to 21 characters",
  },
  Company: {
    short: "CIN",
    label: "CIN (Corporate Identification Number)",
    hint: "21 alphanumeric characters, e.g. U45200MH2010PTC012345",
    max: 21,
    placeholder: "U45200MH2010PTC012345",
    regex: /^[LU]\d{5}[A-Z]{2}\d{4}[A-Z]{3}\d{6}$/,
    error: "VC02 · CIN must be 21 characters: L/U + 5 digits + 2-letter state + 4-digit year + 3 letters + 6 digits",
  },
  LLP: {
    short: "LLPIN",
    label: "LLPIN (LLP Identification Number)",
    hint: "Alphanumeric, e.g. AAB-1234",
    max: 8,
    placeholder: "AAB-1234",
    regex: /^[A-Z]{3}-?\d{4}$/,
    error: "VC02 · LLPIN must be 3 letters followed by 4 digits, e.g. AAB-1234",
  },
};

export const VENDOR_FIELD_LABELS = {
  vtype: "Vendor Type",
  code: "Code",
  name: "Name",
  contact: "Contact Person",
  email: "Email ID",
  fax: "Fax Number",
  url: "Company Website URL",
  narr: "Narration",
  mobile: "Mobile Number",
  gstin: "GST/TIN No",
  gstState: "GST Registered State/UT",
  bankName: "Bank Name",
  ifsc: "IFSC Code",
  acc: "Bank Account Number",
  etype: "Type",
  reg: "Registration No / CIN / LLPIN",
  status: "Status",
  blReason: "Blacklist Reason",
  blOrder: "Order Reference",
  pan: "PAN No",
  epf: "EPF No",
  esi: "ESI No",
  corrL1: "Correspondence – Address Line 1",
  corrL2: "Correspondence – Address Line 2",
  corrCity: "Correspondence – City / Town / Village",
  corrState: "Correspondence – State / UT",
  corrPin: "Correspondence – PIN Code",
  permL1: "Permanent – Address Line 1",
  permL2: "Permanent – Address Line 2",
  permCity: "Permanent – City / Town / Village",
  permState: "Permanent – State / UT",
  permPin: "Permanent – PIN Code",
};

export const isCorpEntity = (etype) => etype === "Company" || etype === "LLP";

export const formatVendorNow = () =>
  new Date().toLocaleString("en-IN", { dateStyle: "medium", timeStyle: "short" });

export const getEffectiveVendor = (v) =>
  v && v.pending && Object.keys(v.pending).length ? { ...v, ...v.pending } : v;

export const formatVendorAddress = (v, prefix) => {
  if (!v) return "—";
  const parts = [
    v[`${prefix}L1`],
    v[`${prefix}L2`],
    v[`${prefix}City`],
    [v[`${prefix}State`], v[`${prefix}Pin`]].filter(Boolean).join(" - "),
  ].filter(Boolean);
  return parts.length ? parts.join(", ") : "—";
};

export const maskVendorField = (key, value, canUnmask) => {
  if (!value) return "—";
  if (canUnmask || !VENDOR_SENSITIVE_FIELDS.includes(key)) return value;
  const s = String(value);
  return s.length <= 4 ? "••••" : "•".repeat(s.length - 4) + s.slice(-4);
};

/* ---------- LocalStorage persistence (ready to swap for WorksService APIs) ---------- */
const getStorageKey = (tenantId) => `${STORAGE_PREFIX}${tenantId || "default"}`;

const readVendors = (tenantId) => {
  try {
    const raw = window.localStorage.getItem(getStorageKey(tenantId));
    if (raw) {
      const parsed = JSON.parse(raw);
      if (Array.isArray(parsed)) return parsed;
    }
  } catch (e) {
    // ignore storage errors
  }
  const seed = JSON.parse(JSON.stringify(vendorMasters.InitialVendors || []));
  try {
    window.localStorage.setItem(getStorageKey(tenantId), JSON.stringify(seed));
  } catch (e) {
    // ignore storage errors
  }
  return seed;
};

const writeVendors = (tenantId, list) => {
  try {
    window.localStorage.setItem(getStorageKey(tenantId), JSON.stringify(list));
  } catch (e) {
    // ignore storage errors
  }
  return list;
};

const getCurrentUserName = (fallbackRole) => {
  const info = window?.Digit?.UserService?.getUser?.()?.info;
  return info?.userName || info?.name || (fallbackRole === "maker" ? "maker01" : fallbackRole || "user");
};

/* ---------- Role & Integration Mode detection + optional dev override ---------- */
const detectDigitVendorRole = () => {
  const roles = (window?.Digit?.UserService?.getUser?.()?.info?.roles || [])
    .map((r) => String(r?.code || "").toUpperCase());

  if (roles.some((r) => ["WMS_VENDOR_ADMIN", "WMS_ADMIN", "ULB_ADMIN", "SUPERUSER"].includes(r))) {
    return "admin";
  }
  if (roles.some((r) => ["WMS_VENDOR_APPROVER", "WMS_APPROVER", "WMS_VERIFIER", "MOE_APPROVER"].includes(r))) {
    return "approver";
  }
  if (roles.some((r) => ["WMS_VENDOR_MAKER", "WMS_CREATOR", "WMS_INITIATOR", "MOE_CREATOR"].includes(r) || r.startsWith("WMS_") || r.startsWith("MOE_"))) {
    return "maker";
  }
  return "maker";
};

export const useVendorMasterContext = () => {
  const readRole = () => {
    try {
      const saved = window.sessionStorage.getItem(SESSION_ROLE_KEY);
      if (saved && ["maker", "approver", "admin"].includes(saved)) return saved;
    } catch (e) {
      // ignore
    }
    return detectDigitVendorRole();
  };

  const readMode = () => {
    try {
      const saved = window.sessionStorage.getItem(SESSION_MODE_KEY);
      if (saved && ["non", "fa"].includes(saved)) return saved;
    } catch (e) {
      // ignore
    }
    return "non";
  };

  const [role, setRoleState] = useState(readRole);
  const [integrationMode, setModeState] = useState(readMode);

  useEffect(() => {
    const sync = () => {
      setRoleState(readRole());
      setModeState(readMode());
    };
    window.addEventListener(CTX_EVENT, sync);
    return () => window.removeEventListener(CTX_EVENT, sync);
  }, []);

  const setRole = useCallback((nextRole) => {
    try {
      window.sessionStorage.setItem(SESSION_ROLE_KEY, nextRole);
    } catch (e) {
      // ignore
    }
    setRoleState(nextRole);
    window.dispatchEvent(new Event(CTX_EVENT));
  }, []);

  const setIntegrationMode = useCallback((nextMode) => {
    try {
      window.sessionStorage.setItem(SESSION_MODE_KEY, nextMode);
    } catch (e) {
      // ignore
    }
    setModeState(nextMode);
    window.dispatchEvent(new Event(CTX_EVENT));
  }, []);

  return {
    role,
    setRole,
    integrationMode,
    setIntegrationMode,
    canUnmask: role === "approver" || role === "admin",
    isMaker: role === "maker",
    isApprover: role === "approver",
    isAdmin: role === "admin",
    isFAIntegrated: integrationMode === "fa",
    detectedRole: detectDigitVendorRole(),
  };
};

/* ---------- Query & Mutation Hooks ---------- */
const queryKeyAll = (tenantId) => ["WORKS_VENDOR_MASTER_ALL", tenantId || "default"];

const invalidateVendorQueries = (qc) => {
  qc.invalidateQueries({ queryKey: ["WORKS_VENDOR_MASTER_ALL"] });
  qc.invalidateQueries({ queryKey: ["WORKS_VENDOR_MASTER_SEARCH"] });
  qc.invalidateQueries({ queryKey: ["WORKS_VENDOR_MASTER_APPROVALS"] });
  qc.invalidateQueries({ queryKey: ["WORKS_VENDOR_MASTER_ONE"] });
};

export const useVendorAll = (tenantId, config = {}) =>
  useQuery({
    queryKey: queryKeyAll(tenantId),
    queryFn: () => readVendors(tenantId),
    staleTime: 0,
    ...config,
  });

export const useVendorSearch = (tenantId, filters = {}, config = {}) => {
  const { vtype = "", name = "", code = "" } = filters;
  return useQuery({
    queryKey: ["WORKS_VENDOR_MASTER_SEARCH", tenantId || "default", vtype, name, code],
    queryFn: () => {
      const all = readVendors(tenantId);
      const n = String(name || "").trim().toLowerCase();
      const c = String(code || "").trim().toLowerCase();
      return all.filter((v) => {
        if (vtype && v.vtype !== vtype) return false;
        const eff = getEffectiveVendor(v);
        if (n && !String(eff.name || "").toLowerCase().includes(n)) return false;
        if (c && !String(v.code || "").toLowerCase().includes(c)) return false;
        return true;
      });
    },
    staleTime: 0,
    ...config,
  });
};

export const useVendorByCode = (tenantId, code, config = {}) =>
  useQuery({
    queryKey: ["WORKS_VENDOR_MASTER_ONE", tenantId || "default", code],
    queryFn: () => {
      const all = readVendors(tenantId);
      const target = String(code || "").toLowerCase();
      return all.find((v) => String(v.code || "").toLowerCase() === target) || null;
    },
    enabled: Boolean(code),
    staleTime: 0,
    ...config,
  });

export const useVendorApprovals = (tenantId, config = {}) =>
  useQuery({
    queryKey: ["WORKS_VENDOR_MASTER_APPROVALS", tenantId || "default"],
    queryFn: () => readVendors(tenantId).filter((v) => v.approval === "Pending Approval"),
    staleTime: 0,
    ...config,
  });

export const useCreateVendor = (tenantId) => {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: async ({ vendor, role = "maker" }) => {
      const all = readVendors(tenantId);
      const ts = formatVendorNow();
      const user = getCurrentUserName(role);
      const record = {
        ...vendor,
        prevName: "",
        approval: "Pending Approval",
        pending: {},
        created: ts,
        updated: ts,
        history: [{ u: user, t: ts, a: "Created & submitted", r: "" }],
      };
      writeVendors(tenantId, [record, ...all]);
      return record;
    },
    onSuccess: () => invalidateVendorQueries(qc),
  });
};

export const useModifyVendor = (tenantId) => {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: async ({ code, updatedData, role = "maker" }) => {
      const all = readVendors(tenantId);
      const idx = all.findIndex((v) => v.code === code);
      if (idx === -1) throw new Error(`Vendor ${code} not found`);

      const base = all[idx];
      const changes = {};
      Object.keys(updatedData).forEach((k) => {
        if (k !== "vtype" && k !== "code" && updatedData[k] !== (base[k] ?? "")) {
          changes[k] = updatedData[k];
        }
      });

      if (!Object.keys(changes).length && base.approval !== "Rejected") {
        const err = new Error("NO_CHANGES");
        err.code = "NO_CHANGES";
        throw err;
      }

      const sensitive = VENDOR_SENSITIVE_FIELDS.some((k) => k in changes);
      if (changes.name) {
        changes.prevName = base.name;
      }

      const ts = formatVendorNow();
      const user = getCurrentUserName(role);
      const changedLabels = Object.keys(changes)
        .filter((k) => k !== "prevName")
        .map((k) => VENDOR_FIELD_LABELS[k] || k)
        .join(", ");

      const nextRecord = {
        ...base,
        pending: changes,
        approval: "Pending Approval",
        updated: ts,
        history: [
          ...(base.history || []),
          {
            u: user,
            t: ts,
            a: `Modified & submitted${sensitive ? " (sensitive change – new version)" : ""}`,
            r: changedLabels,
          },
        ],
      };

      const nextList = [...all];
      nextList[idx] = nextRecord;
      writeVendors(tenantId, nextList);
      return nextRecord;
    },
    onSuccess: () => invalidateVendorQueries(qc),
  });
};

export const useApproveVendor = (tenantId) => {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: async ({ code, remark = "" }) => {
      const all = readVendors(tenantId);
      const idx = all.findIndex((v) => v.code === code);
      if (idx === -1) throw new Error(`Vendor ${code} not found`);

      const base = all[idx];
      const isMod = base.pending && Object.keys(base.pending).length > 0;
      const ts = formatVendorNow();
      const user = getCurrentUserName("approver");

      const nextRecord = {
        ...base,
        ...(isMod ? base.pending : {}),
        pending: null,
        approval: "Approved",
        updated: ts,
        history: [
          ...(base.history || []),
          { u: user, t: ts, a: "Approved", r: remark.trim() },
        ],
      };

      const nextList = [...all];
      nextList[idx] = nextRecord;
      writeVendors(tenantId, nextList);
      return nextRecord;
    },
    onSuccess: () => invalidateVendorQueries(qc),
  });
};

export const useRejectVendor = (tenantId) => {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: async ({ code, remark }) => {
      if (!String(remark || "").trim()) {
        throw new Error("A remark is mandatory on rejection");
      }
      const all = readVendors(tenantId);
      const idx = all.findIndex((v) => v.code === code);
      if (idx === -1) throw new Error(`Vendor ${code} not found`);

      const base = all[idx];
      const ts = formatVendorNow();
      const user = getCurrentUserName("approver");

      const nextRecord = {
        ...base,
        approval: "Rejected",
        updated: ts,
        history: [
          ...(base.history || []),
          { u: user, t: ts, a: "Rejected – returned to initiator", r: remark.trim() },
        ],
      };

      const nextList = [...all];
      nextList[idx] = nextRecord;
      writeVendors(tenantId, nextList);
      return nextRecord;
    },
    onSuccess: () => invalidateVendorQueries(qc),
  });
};

export const useChangeVendorStatus = (tenantId) => {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: async ({ code, status, blReason = "", blOrder = "", remark = "" }) => {
      if (status === "Blacklisted/Debarred" && (!blReason.trim() || !blOrder.trim())) {
        throw new Error("VC07 · Reason and order reference are required");
      }
      const all = readVendors(tenantId);
      const idx = all.findIndex((v) => v.code === code);
      if (idx === -1) throw new Error(`Vendor ${code} not found`);

      const base = all[idx];
      const nextPending = base.pending ? { ...base.pending } : null;
      if (nextPending && "status" in nextPending) delete nextPending.status;

      const ts = formatVendorNow();
      const user = getCurrentUserName("admin");

      const nextRecord = {
        ...base,
        status,
        pending: nextPending,
        blReason: status === "Blacklisted/Debarred" ? blReason.trim() : "",
        blOrder: status === "Blacklisted/Debarred" ? blOrder.trim() : "",
        updated: ts,
        history: [
          ...(base.history || []),
          { u: user, t: ts, a: `Status changed to ${status}`, r: remark.trim() },
        ],
      };

      const nextList = [...all];
      nextList[idx] = nextRecord;
      writeVendors(tenantId, nextList);
      return nextRecord;
    },
    onSuccess: () => invalidateVendorQueries(qc),
  });
};

export const useFetchFAVendor = () =>
  useMutation({
    mutationFn: async (faCode) => {
      const key = String(faCode || "").trim().toUpperCase();
      const match = vendorMasters.FAMaster?.[key] || null;
      return match ? { ...match } : null;
    },
  });

/* ---------- Form Value Mapping Helpers ---------- */
export const mapVendorToFormValues = (vendor, isEdit = false) => {
  const base = vendor ? getEffectiveVendor(vendor) : {};
  const etype = base.etype || "Firm";
  const corrKeys = ["L1", "L2", "City", "State", "Pin"];
  const sameAsCorrespondence =
    Boolean(base.corrL1) &&
    corrKeys.every((a) => (base[`corr${a}`] || "") === (base[`perm${a}`] || ""));

  return {
    _isEdit: Boolean(isEdit),
    vtype: base.vtype || "Contractor",
    code: base.code || "",
    name: base.name || "",
    prevName: base.prevName || "—",
    etype,
    regFirm: etype === "Firm" ? base.reg || "" : "",
    regCompany: etype === "Company" ? base.reg || "" : "",
    regLlp: etype === "LLP" ? base.reg || "" : "",
    status: base.status || "Active",
    blReason: base.blReason || "",
    blOrder: base.blOrder || "",
    corrL1: base.corrL1 || "",
    corrL2: base.corrL2 || "",
    corrCity: base.corrCity || "",
    corrState: base.corrState || "",
    corrPin: base.corrPin || "",
    sameAsCorrespondence,
    permL1: base.permL1 || "",
    permL2: base.permL2 || "",
    permCity: base.permCity || "",
    permState: base.permState || "",
    permPin: base.permPin || "",
    contact: base.contact || "",
    mobile: base.mobile || "",
    email: base.email || "",
    fax: base.fax || "",
    url: isCorpEntity(etype) ? base.url || "" : "",
    narr: base.narr || "",
    gstin: base.gstin || "",
    pan: base.pan || "",
    gstState: base.gstState || "",
    epf: base.epf || "",
    esi: base.esi || "",
    bankName: base.bankName || "",
    ifsc: base.ifsc || "",
    acc: base.acc || "",
  };
};

export const mapFormValuesToVendor = (values, existingVendor = null) => {
  const clean = (val) => String(val ?? "").trim();
  const upper = (val) => clean(val).toUpperCase();

  const etype = values.etype || "Firm";
  const reg =
    etype === "Firm"
      ? upper(values.regFirm)
      : etype === "Company"
      ? upper(values.regCompany)
      : etype === "LLP"
      ? upper(values.regLlp)
      : "";

  const status = clean(values.status);
  const isBL = status === "Blacklisted/Debarred";

  const sameAddr = Boolean(values.sameAsCorrespondence);

  return {
    vtype: existingVendor ? existingVendor.vtype : clean(values.vtype),
    code: existingVendor ? existingVendor.code : upper(values.code),
    name: clean(values.name),
    etype,
    reg,
    status,
    blReason: isBL ? clean(values.blReason) : "",
    blOrder: isBL ? clean(values.blOrder) : "",
    corrL1: clean(values.corrL1),
    corrL2: clean(values.corrL2),
    corrCity: clean(values.corrCity),
    corrState: clean(values.corrState),
    corrPin: clean(values.corrPin),
    permL1: sameAddr ? clean(values.corrL1) : clean(values.permL1),
    permL2: sameAddr ? clean(values.corrL2) : clean(values.permL2),
    permCity: sameAddr ? clean(values.corrCity) : clean(values.permCity),
    permState: sameAddr ? clean(values.corrState) : clean(values.permState),
    permPin: sameAddr ? clean(values.corrPin) : clean(values.permPin),
    contact: clean(values.contact),
    mobile: clean(values.mobile),
    email: clean(values.email),
    fax: clean(values.fax),
    url: isCorpEntity(etype) ? clean(values.url) : "",
    narr: clean(values.narr),
    gstin: upper(values.gstin),
    pan: upper(values.pan),
    gstState: clean(values.gstState),
    epf: upper(values.epf),
    esi: upper(values.esi),
    bankName: clean(values.bankName),
    ifsc: upper(values.ifsc),
    acc: clean(values.acc),
  };
};
