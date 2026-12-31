import React, { useCallback, useEffect, useMemo, useRef, useState } from "react";
import { useTranslation } from "react-i18next";
import { useParams } from "react-router-dom";
import { Loader, Toast } from "@nudmcdgnpm/digit-ui-react-components";
import FormBuilder from "../../../components/form-builder/FormBuilder";
import UnsavedPrompt from "../../../components/form-builder/UnsavedPrompt";
import { makeTr, FB_MESSAGES } from "../../../components/form-builder/formEngine";
import { loadOptions } from "../../../utils/loadOptions";
import vendorMasterForm from "../../../config/vendorMaster.form.json";
import vendorMessages from "../../../config/vendorMaster.messages.json";
import { makeValidateVendorMaster } from "../../../config/vendorMaster.validate";
import VendorMasterTopBar from "./VendorMasterTopBar";
import { ChangeStatusModal, VendorHistoryModal } from "./VendorModals";

const ADDR_SUFFIXES = ["L1", "L2", "City", "State", "Pin"];

export default function VendorForm({
  parentRoute = "/works-ui/employee/works",
  mode = "create", // "create" | "edit"
}) {
  const isEdit = mode === "edit";
  const { t } = useTranslation();
  const navigate = Digit.Hooks.useCustomNavigate();
  const { code: rawCode } = useParams();
  const decodedCode = rawCode ? decodeURIComponent(rawCode) : "";
  const tenantId = Digit.ULBService.getCurrentTenantId();
  const tr = useMemo(() => makeTr(t, { ...FB_MESSAGES, ...vendorMessages }), [t]);

  const ctx = Digit.Hooks.works.useVendorMasterContext();
  const {
    VENDOR_GST_REGEX,
    VENDOR_GST_CODE_TO_STATE,
    mapVendorToFormValues,
    mapFormValuesToVendor,
  } = Digit.Hooks.works;

  const { data: allVendors = [] } = Digit.Hooks.works.useVendorAll(tenantId);
  const { data: approvals = [] } = Digit.Hooks.works.useVendorApprovals(tenantId);
  const { data: existingVendor, isLoading: vendorLoading } = Digit.Hooks.works.useVendorByCode(
    tenantId,
    decodedCode,
    { enabled: isEdit && Boolean(decodedCode) }
  );

  const { mutateAsync: createVendor } = Digit.Hooks.works.useCreateVendor(tenantId);
  const { mutateAsync: modifyVendor } = Digit.Hooks.works.useModifyVendor(tenantId);
  const { mutateAsync: changeStatus, isPending: statusBusy } =
    Digit.Hooks.works.useChangeVendorStatus(tenantId);
  const { mutateAsync: fetchFAVendor } = Digit.Hooks.works.useFetchFAVendor();

  const formApiRef = useRef(null);
  const [formKey, setFormKey] = useState(0);
  const [dirty, setDirty] = useState(false);
  const [toast, setToast] = useState(null);

  // F&A integration fetch state
  const [faCodeInput, setFaCodeInput] = useState("");
  const [faMsg, setFaMsg] = useState("");
  const [faFetchedFields, setFaFetchedFields] = useState([]);
  const [faSeedVendor, setFaSeedVendor] = useState(null);

  // Auto-derived from GSTIN tracking
  const [gstAutoFields, setGstAutoFields] = useState({ pan: false, gstState: false });
  const gstAutoRef = useRef({ pan: false, gstState: false });

  // Modals (edit mode)
  const [showHistory, setShowHistory] = useState(false);
  const [showStatusModal, setShowStatusModal] = useState(false);

  const showToast = (label, isError = false) => {
    setToast({ label, isError });
    setTimeout(() => setToast(null), 4200);
  };

  // Reset F&A state if mode switches back to non-F&A
  useEffect(() => {
    if (!ctx.isFAIntegrated && faFetchedFields.length) {
      setFaFetchedFields([]);
      setFaSeedVendor(null);
      setFaMsg("");
    }
  }, [ctx.isFAIntegrated, faFetchedFields.length]);

  const initialValues = useMemo(() => {
    if (isEdit) {
      return mapVendorToFormValues(existingVendor, true);
    }
    if (faSeedVendor) {
      return mapVendorToFormValues({ status: "Active", ...faSeedVendor }, false);
    }
    return mapVendorToFormValues(null, false);
  }, [isEdit, existingVendor, faSeedVendor, mapVendorToFormValues]);

  // Initialize gstAutoFields when initialValues has a valid GSTIN
  useEffect(() => {
    const g = String(initialValues?.gstin || "").trim().toUpperCase();
    if (VENDOR_GST_REGEX.test(g)) {
      const sn = VENDOR_GST_CODE_TO_STATE[g.slice(0, 2)];
      const next = { pan: true, gstState: Boolean(sn) };
      gstAutoRef.current = next;
      setGstAutoFields(next);
    } else {
      const next = { pan: false, gstState: false };
      gstAutoRef.current = next;
      setGstAutoFields(next);
    }
  }, [initialValues, VENDOR_GST_REGEX, VENDOR_GST_CODE_TO_STATE]);

  const formConfig = useMemo(
    () => ({
      ...vendorMasterForm,
      title: isEdit ? `${tr("WORKS_VM_EDIT_TITLE")} – ${decodedCode}` : "WORKS_VM_FORM_TITLE",
      subtitle: isEdit ? "WORKS_VM_EDIT_SUBTITLE" : "WORKS_VM_FORM_SUBTITLE",
      submitLabel: isEdit ? "WORKS_VM_BTN_SAVE_SUBMIT" : "WORKS_VM_BTN_SUBMIT",
    }),
    [isEdit, decodedCode, tr]
  );

  const validateFn = useMemo(
    () =>
      makeValidateVendorMaster({
        existingVendors: allVendors,
        selfCode: isEdit ? existingVendor?.code || decodedCode : null,
      }),
    [allVendors, isEdit, existingVendor, decodedCode]
  );

  // Compute dynamically disabled fields (Modify locks, F&A locks, GSTIN auto-fill locks)
  const disabledFields = useMemo(() => {
    const set = new Set();
    if (isEdit) {
      set.add("vtype");
      set.add("code");
    }
    if (!isEdit && ctx.isFAIntegrated) {
      faFetchedFields.forEach((f) => set.add(f));
    }
    if (gstAutoFields.pan) set.add("pan");
    if (gstAutoFields.gstState) set.add("gstState");
    return set;
  }, [isEdit, ctx.isFAIntegrated, faFetchedFields, gstAutoFields]);

  // Compute field label badges ("F&A", "Auto from GSTIN")
  const fieldBadges = useMemo(() => {
    const badges = {};
    if (!isEdit && ctx.isFAIntegrated) {
      faFetchedFields.forEach((f) => {
        badges[f] = { label: "F&A", tone: "info" };
      });
    }
    if (gstAutoFields.pan) {
      badges.pan = { label: "Auto from GSTIN", tone: "auto" };
    }
    if (gstAutoFields.gstState) {
      badges.gstState = { label: "Auto from GSTIN", tone: "auto" };
    }
    return badges;
  }, [isEdit, ctx.isFAIntegrated, faFetchedFields, gstAutoFields]);

  // Live reactive handlers: GSTIN → PAN + State auto-fill, Same-as-correspondence sync
  const handleValuesChange = useCallback(
    (vals) => {
      if (!formApiRef.current) return;
      const updates = [];

      // 1. GSTIN -> PAN & GST State/UT
      const g = String(vals.gstin || "").trim().toUpperCase();
      const prevAuto = gstAutoRef.current;
      if (VENDOR_GST_REGEX.test(g)) {
        const derivedPan = g.slice(2, 12);
        const derivedState = VENDOR_GST_CODE_TO_STATE[g.slice(0, 2)] || "";
        if (vals.pan !== derivedPan) updates.push(["pan", derivedPan]);
        if (derivedState && vals.gstState !== derivedState) {
          updates.push(["gstState", derivedState]);
        }
        const nextAuto = { pan: true, gstState: Boolean(derivedState) };
        if (nextAuto.pan !== prevAuto.pan || nextAuto.gstState !== prevAuto.gstState) {
          gstAutoRef.current = nextAuto;
          setGstAutoFields(nextAuto);
        }
      } else if (prevAuto.pan || prevAuto.gstState) {
        if (prevAuto.pan && !faFetchedFields.includes("pan") && vals.pan) {
          updates.push(["pan", ""]);
        }
        if (prevAuto.gstState && !faFetchedFields.includes("gstState") && vals.gstState) {
          updates.push(["gstState", ""]);
        }
        const nextAuto = { pan: false, gstState: false };
        gstAutoRef.current = nextAuto;
        setGstAutoFields(nextAuto);
      }

      // 2. Same as correspondence address live sync
      if (vals.sameAsCorrespondence) {
        ADDR_SUFFIXES.forEach((suffix) => {
          const cv = vals[`corr${suffix}`] ?? "";
          if ((vals[`perm${suffix}`] ?? "") !== cv) {
            updates.push([`perm${suffix}`, cv]);
          }
        });
      }

      if (updates.length > 0) {
        formApiRef.current.setValues(updates);
      }
    },
    [VENDOR_GST_REGEX, VENDOR_GST_CODE_TO_STATE, faFetchedFields]
  );

  const handleFAFetch = async () => {
    const match = await fetchFAVendor(faCodeInput);
    if (!match) {
      setFaMsg(
        "Not found in F&A – enter details manually; the vendor will be created in F&A after approval."
      );
      setFaFetchedFields([]);
      return;
    }
    const locked = Object.keys(match).filter((k) => k !== "vtype");
    setFaFetchedFields(locked);
    setFaSeedVendor(match);
    setFaMsg("");
    setFormKey((k) => k + 1);
    showToast("Vendor details fetched from F&A. Fill the Works-only fields (e.g. CIN, Status).");
  };

  const handleReset = () => {
    setFaFetchedFields([]);
    setFaSeedVendor(null);
    setFaCodeInput("");
    setFaMsg("");
    formApiRef.current?.reset?.();
    setFormKey((k) => k + 1);
  };

  const handleCancel = () => {
    if (dirty && !window.confirm(tr("FB_UNSAVED"))) return;
    navigate(`${parentRoute}/vendor-master`);
  };

  const handleSubmit = async (cleanValues, { warnings = {} } = {}) => {
    const warnList = Object.values(warnings).filter(Boolean);
    if (warnList.length > 0) {
      const ok = window.confirm(
        `Warnings:\n\n${warnList.join("\n")}\n\nNothing is merged automatically. Continue and submit?`
      );
      if (!ok) {
        const err = new Error("Submission cancelled by user");
        err.cancelled = true;
        throw err;
      }
    }

    const vendorPayload = mapFormValuesToVendor(cleanValues, isEdit ? existingVendor : null);

    if (!isEdit) {
      await createVendor({ vendor: vendorPayload, role: ctx.role });
      setFaFetchedFields([]);
      setFaSeedVendor(null);
      setFaCodeInput("");
      setDirty(false);
      showToast(`Vendor ${vendorPayload.code} submitted – status: Pending Approval`);
      setFormKey((k) => k + 1);
    } else {
      try {
        await modifyVendor({
          code: existingVendor.code,
          updatedData: vendorPayload,
          role: ctx.role,
        });
        setDirty(false);
        showToast(
          "Changes saved and forwarded for approval. Last approved details remain in force."
        );
        setTimeout(() => {
          navigate(`${parentRoute}/vendor-master`);
        }, 700);
      } catch (e) {
        if (e?.code === "NO_CHANGES") {
          showToast("No changes to save", true);
          const cancelErr = new Error("No changes");
          cancelErr.cancelled = true;
          throw cancelErr;
        }
        throw e;
      }
    }
  };

  const handleStatusSave = async (payload) => {
    await changeStatus(payload);
    setShowStatusModal(false);
    showToast("Status updated");
    navigate(`${parentRoute}/vendor-master`);
  };

  if (isEdit && vendorLoading) {
    return (
      <div className="cap-page" style={{ display: "grid", placeItems: "center", minHeight: 320 }}>
        <Loader />
      </div>
    );
  }

  if (isEdit && !existingVendor) {
    return (
      <div className="cap-page">
        <VendorMasterTopBar
          parentRoute={parentRoute}
          activeTab="edit"
          breadcrumbCurrent="Modify Vendor"
          backTo={`${parentRoute}/vendor-master`}
          ctx={ctx}
          pendingCount={approvals.length}
        />
        <div className="moe-card">
          <div className="vm-empty">Vendor &ldquo;{decodedCode}&rdquo; not found.</div>
        </div>
      </div>
    );
  }

  const isReadOnlyForm = !ctx.isMaker && !isEdit;
  const lastHistoryRemark =
    existingVendor?.history?.length > 0
      ? existingVendor.history[existingVendor.history.length - 1].r
      : "";

  const footerExtraActions = isEdit ? (
    <>
      <button
        type="button"
        className="fb-btn fb-btn--secondary"
        onClick={() => setShowHistory(true)}
      >
        {tr("WORKS_VM_BTN_VIEW_HISTORY")}
      </button>
      {ctx.isAdmin && (
        <button
          type="button"
          className="fb-btn fb-btn--secondary"
          onClick={() => setShowStatusModal(true)}
        >
          {tr("WORKS_VM_BTN_CHANGE_STATUS")}
        </button>
      )}
    </>
  ) : (
    <button type="button" className="fb-btn fb-btn--secondary" onClick={handleReset}>
      {tr("WORKS_VM_BTN_RESET")}
    </button>
  );

  return (
    <div className="cap-page">
      <UnsavedPrompt when={dirty} message={tr("FB_UNSAVED")} />

      <VendorMasterTopBar
        parentRoute={parentRoute}
        activeTab={isEdit ? "edit" : "create"}
        breadcrumbCurrent={
          isEdit
            ? `${tr("WORKS_VM_EDIT_TITLE")} (${existingVendor.code})`
            : tr("WORKS_VM_TAB_CREATE")
        }
        backTo={`${parentRoute}/vendor-master`}
        onBack={handleCancel}
        ctx={ctx}
        pendingCount={approvals.length}
      />

      {isReadOnlyForm && (
        <div className="moe-banner moe-banner--warn">
          Only a Maker (ULB Master User) can create vendors.
        </div>
      )}

      {ctx.isFAIntegrated && (
        <div className="moe-banner moe-banner--info">
          <b>F&amp;A Integrated mode.</b> Existing vendors are fetched from Finance &amp; Accounts
          and are not re-entered. New vendors are created here and reflected in F&amp;A after
          approval.
          {!isEdit && (
            <div className="vm-fa-bar">
              <input
                type="text"
                className="vm-input"
                style={{ maxWidth: 300 }}
                placeholder="Enter F&A vendor code (try FA-1001)"
                value={faCodeInput}
                onChange={(e) => setFaCodeInput(e.target.value)}
              />
              <button
                type="button"
                className="vm-btn vm-btn--primary vm-btn--sm"
                onClick={handleFAFetch}
                disabled={isReadOnlyForm}
              >
                Fetch from F&amp;A
              </button>
              {faMsg && <span className="vm-hint">{faMsg}</span>}
            </div>
          )}
        </div>
      )}

      {isEdit && existingVendor?.approval === "Rejected" && (
        <div className="moe-banner moe-banner--err">
          <b>Returned by approver:</b> {lastHistoryRemark || "Please review"} — correct and
          re-submit.
        </div>
      )}

      {isEdit && (
        <div className="moe-banner moe-banner--warn">
          Changes to <b>GST/TIN, PAN or Bank details</b> create a new version, are audited and need
          verification (VC08). The last approved details stay in force until approval.
        </div>
      )}

      <FormBuilder
        key={`${isEdit ? existingVendor?.code : "create"}_${formKey}`}
        config={formConfig}
        t={t}
        messages={vendorMessages}
        initialValues={initialValues}
        loadOptions={loadOptions}
        validate={validateFn}
        onSubmit={handleSubmit}
        onCancel={isEdit ? handleCancel : undefined}
        onDirtyChange={setDirty}
        onValuesChange={handleValuesChange}
        apiRef={formApiRef}
        initialOpenSections="all"
        readOnly={isReadOnlyForm}
        disabledFields={disabledFields}
        fieldBadges={fieldBadges}
        footerExtraActions={footerExtraActions}
      />

      {showHistory && (
        <VendorHistoryModal
          vendor={existingVendor}
          onClose={() => setShowHistory(false)}
        />
      )}

      {showStatusModal && (
        <ChangeStatusModal
          vendor={existingVendor}
          onClose={() => setShowStatusModal(false)}
          onSave={handleStatusSave}
          busy={statusBusy}
        />
      )}

      {toast && (
        <Toast
          error={toast.isError}
          label={toast.label}
          onClose={() => setToast(null)}
        />
      )}
    </div>
  );
}
