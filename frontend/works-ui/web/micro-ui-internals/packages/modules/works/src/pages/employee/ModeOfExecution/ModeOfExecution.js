import React, { useEffect, useMemo, useState } from "react";
import { useTranslation } from "react-i18next";
import { Link, useLocation, useParams } from "react-router-dom";
import { Loader, Toast } from "@nudmcdgnpm/digit-ui-react-components";
import FormBuilder from "../../../components/form-builder/FormBuilder";
import UnsavedPrompt from "../../../components/form-builder/UnsavedPrompt";
import { makeTr, FB_MESSAGES } from "../../../components/form-builder/formEngine";
import { loadOptions } from "../../../utils/loadOptions";
import modeOfExecutionForm from "../../../config/modeOfExecution.form.json";
import messages from "../../../config/modeOfExecution.messages.json";
import { makeValidateModeOfExecution } from "../../../config/modeOfExecution.validate";
import { modeOfExecutionTableRules } from "../../../config/modeOfExecution.tableRules";
import "./modeOfExecution.css";

const formatDateShort = (val) => {
  if (!val) return "—";
  const d = new Date(val);
  if (Number.isNaN(d.getTime())) return String(val);
  return d.toISOString().slice(0, 10);
};

export default function ModeOfExecution({ parentRoute = "/works-ui/employee/works" }) {
  const { t } = useTranslation();
  const navigate = Digit.Hooks.useCustomNavigate();
  const location = useLocation();
  const { componentId } = useParams();
  const tenantId = Digit.ULBService.getCurrentTenantId();
  const tr = useMemo(() => makeTr(t, { ...FB_MESSAGES, ...messages }), [t]);

  const { data: mdms } = Digit.Hooks.works.useModeOfExecutionMdms(tenantId);
  const cfg = mdms?.config || {
    dpLimit: 25000,
    l1Limit: 500000,
    minSellers: 3,
    minBidDays: 21,
    allowBidAnyValue: true,
    performanceSecurityMandatory: false,
  };

  const { mutateAsync: saveDraft } = Digit.Hooks.works.useSaveModeOfExecutionDraft();
  const { mutateAsync: submitMoe } = Digit.Hooks.works.useSubmitModeOfExecution();

  // Context passed from Mode of Execution Search screen
  const state = location.state || {};
  const actionPlan = state.actionPlan || {};
  const project = state.project || {};
  const component = state.component || {};

  const compNumber =
    component.componentNumber || decodeURIComponent(componentId || "") || "—";
  const compDisplayName =
    component.componentName ||
    component.name ||
    project.projectName ||
    project.name ||
    compNumber;
  const approvedAmount =
    Number(component.approvedAmount ?? component.estimatedCost ?? project.estimatedCost ?? 0) || 0;
  const planStart = formatDateShort(actionPlan.startDate || project.startDate);
  const planEnd = formatDateShort(actionPlan.endDate || project.endDate);

  // Fetch existing Mode of Execution record for this component (if any) so we can prefill & _update
  const { data: existingList = [], isLoading: existingLoading } = Digit.Hooks.works.useSearchModeOfExecution(
    tenantId,
    {
      componentNumbers: compNumber,
      withChildren: true,
      ...(project?.projectId ? { projectIds: project.projectId } : {}),
    },
    { enabled: Boolean(tenantId && compNumber && compNumber !== "—") }
  );

  const [savedRecord, setSavedRecord] = useState(state.existingMoe || null);
  const existingRecord = savedRecord || existingList[0] || null;

  const [dirty, setDirty] = useState(false);
  const [status, setStatus] = useState("NEW"); // NEW | DRAFT | SUBMITTED
  const [appNumber, setAppNumber] = useState("");
  const [submittedMoe, setSubmittedMoe] = useState(null);
  const [toast, setToast] = useState(null);

  // Navigate to Acknowledgement in an effect so UnsavedPrompt is already disarmed
  useEffect(() => {
    if (submittedMoe) {
      const moeNo =
        submittedMoe.applicationNumber || submittedMoe.moeNumber || submittedMoe.id || "";
      const target = moeNo
        ? `${parentRoute}/mode-of-execution/acknowledgement/${encodeURIComponent(moeNo)}`
        : `${parentRoute}/mode-of-execution/acknowledgement`;
      navigate(target, {
        replace: true,
        state: {
          moe: submittedMoe,
          moeNumber: moeNo,
          actionPlan,
          project,
          component,
        },
      });
    }
  }, [submittedMoe]); // eslint-disable-line react-hooks/exhaustive-deps

  useEffect(() => {
    if (existingRecord) {
      if (existingRecord.applicationNumber) setAppNumber(existingRecord.applicationNumber);
      if (existingRecord.declarationAccepted) {
        setStatus("SUBMITTED");
      } else if (existingRecord.id) {
        setStatus("DRAFT");
      }
    }
  }, [existingRecord]);

  const showToast = (label, isError = false) => {
    setToast({ label, isError });
    setTimeout(() => setToast(null), 4000);
  };

  const baseInitialValues = useMemo(
    () => ({
      componentLabel: `${compDisplayName} – ${compNumber}`,
      approvedAmount: approvedAmount ? String(approvedAmount) : "",
    }),
    [compDisplayName, compNumber, approvedAmount]
  );

  const initialValues = useMemo(
    () => Digit.Hooks.works.mapModeOfExecutionToFormValues(existingRecord, baseInitialValues),
    [existingRecord, baseInitialValues]
  );

  const validateFn = useMemo(
    () =>
      makeValidateModeOfExecution({
        cfg,
        planStart: planStart !== "—" ? planStart : "",
        planEnd: planEnd !== "—" ? planEnd : "",
      }),
    [cfg, planStart, planEnd]
  );

  const existingRecordWithSelectedId = useMemo(() => {
    if (!existingRecord) return null;
    const sel = (existingRecord.sellers || []).find(
      (s) => s.sellerRole === "SELECTED" || s.isSelected
    );
    return {
      ...existingRecord,
      selectedSellerId: sel?.id,
    };
  }, [existingRecord]);

  const handleSaveDraft = async (data) => {
    try {
      const res = await saveDraft({
        values: data,
        tenantId,
        actionPlan,
        project,
        component,
        existingRecord: existingRecordWithSelectedId,
      });
      setSavedRecord(res);
      if (res?.applicationNumber) setAppNumber(res.applicationNumber);
      setStatus("DRAFT");
      setDirty(false);
      showToast(
        `${tr("WORKS_MOE_TOAST_DRAFT_SAVED")}${res?.applicationNumber ? ` (${res.applicationNumber})` : ""}`
      );
    } catch (e) {
      const msg =
        e?.response?.data?.Errors?.[0]?.message ||
        e?.message ||
        tr("WORKS_MOE_TOAST_SAVE_FAILED");
      showToast(msg, true);
      throw e;
    }
  };

  const handleSubmit = async (data) => {
    try {
      const res = await submitMoe({
        values: data,
        tenantId,
        actionPlan,
        project,
        component,
        existingRecord: existingRecordWithSelectedId,
      });
      setSavedRecord(res);
      if (res?.applicationNumber) setAppNumber(res.applicationNumber);
      setStatus("SUBMITTED");
      setDirty(false);
      setSubmittedMoe(res || { applicationNumber: appNumber });
    } catch (e) {
      const msg =
        e?.response?.data?.Errors?.[0]?.message ||
        e?.message ||
        tr("WORKS_MOE_TOAST_SUBMIT_FAILED");
      showToast(msg, true);
      throw e;
    }
  };

  const handleBack = () => {
    if (dirty && !window.confirm(tr("FB_UNSAVED"))) return;
    navigate(`${parentRoute}/mode-of-execution`);
  };

  const formattedUlb = useMemo(() => {
    if (!tenantId) return "—";
    const code = `TENANT_TENANTS_${tenantId.toUpperCase().replace(/\./g, "_")}`;
    const translated = t(code);
    if (translated && translated !== code) return translated;
    return tenantId.split(".").pop()?.toUpperCase() || tenantId;
  }, [tenantId, t]);

  const statusLabel =
    status === "SUBMITTED"
      ? tr("WORKS_MOE_STATUS_SUBMITTED")
      : status === "DRAFT"
      ? tr("WORKS_MOE_STATUS_DRAFT")
      : dirty
      ? t("WORKS_AP_STATUS_UNSAVED", "Unsaved changes")
      : tr("WORKS_MOE_STATUS_NEW");

  if (existingLoading && !savedRecord) {
    return (
      <div className="cap-page" style={{ display: "grid", placeItems: "center", minHeight: 320 }}>
        <Loader />
      </div>
    );
  }

  return (
    <div className="cap-page">
      <UnsavedPrompt when={dirty} message={tr("FB_UNSAVED")} />

      {/* Top Breadcrumb & Context Bar — identical to CreateActionPlan */}
      <div className="cap-topbar">
        <div className="cap-topbar__left">
          <button
            type="button"
            className="cap-back-btn"
            onClick={handleBack}
            aria-label={tr("WORKS_MOE_BACK_TO_SEARCH")}
          >
            <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2.2" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
              <line x1="19" y1="12" x2="5" y2="12" />
              <polyline points="12 19 5 12 12 5" />
            </svg>
            <span>{tr("WORKS_MOE_BACK_TO_SEARCH")}</span>
          </button>

          <nav className="cap-breadcrumbs" aria-label="Breadcrumb">
            <Link to="/works-ui/employee" className="cap-breadcrumb-link">
              {t("ES_COMMON_HOME", "Home")}
            </Link>
            <span className="cap-breadcrumb-sep" aria-hidden="true">/</span>
            <Link to={`${parentRoute}/inbox`} className="cap-breadcrumb-link">
              {t("ACTION_TEST_WORKS", "Works")}
            </Link>
            <span className="cap-breadcrumb-sep" aria-hidden="true">/</span>
            <Link to={`${parentRoute}/mode-of-execution`} className="cap-breadcrumb-link">
              {tr("WORKS_MOE_TITLE")}
            </Link>
            <span className="cap-breadcrumb-sep" aria-hidden="true">/</span>
            <span className="cap-breadcrumb-current" aria-current="page">
              {tr("WORKS_MOE_SELECTION_TITLE")}
            </span>
          </nav>
        </div>

        <div className="cap-topbar__right">
          <span className="cap-meta-pill" title={tenantId}>
            <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
              <path d="M3 21h18" />
              <path d="M5 21V7l8-4v18" />
              <path d="M19 21V11l-6-4" />
            </svg>
            <span>{t("WORKS_AP_ULB", "ULB")}: <strong>{formattedUlb}</strong></span>
          </span>

          <span className={`cap-status-pill ${status === "SUBMITTED" ? "is-clean" : dirty ? "is-dirty" : "is-clean"}`}>
            <span className="cap-status-dot" aria-hidden="true" />
            {statusLabel}
            {appNumber ? ` · ${appNumber}` : ""}
          </span>
        </div>
      </div>

      {/* Action Plan & Component Context Card */}
      <div className="moe-card" style={{ marginBottom: "16px" }}>
        <div className="moe-kv-grid">
          <div className="moe-kv-item">
            <span className="moe-kv-item__label">{tr("WORKS_MOE_ACTION_PLAN_ID")}</span>
            <span className="moe-kv-item__val">
              {actionPlan.actionPlanNumber || existingRecord?.actionPlanNumber || actionPlan.applicationNumber || "—"}
            </span>
          </div>
          <div className="moe-kv-item">
            <span className="moe-kv-item__label">{tr("WORKS_MOE_PROJECT_NAME")}</span>
            <span className="moe-kv-item__val">
              {project.projectName || project.name || existingRecord?.projectId || "—"}
            </span>
          </div>
          <div className="moe-kv-item">
            <span className="moe-kv-item__label">{tr("WORKS_MOE_FINANCIAL_YEAR")}</span>
            <span className="moe-kv-item__val">
              {actionPlan.financialYear || existingRecord?.financialYear || "—"}
            </span>
          </div>
          <div className="moe-kv-item">
            <span className="moe-kv-item__label">{tr("WORKS_MOE_SCHEME")}</span>
            <span className="moe-kv-item__val">
              {actionPlan.schemeCode || actionPlan.scheme || existingRecord?.scheme || "—"}
            </span>
          </div>
          <div className="moe-kv-item">
            <span className="moe-kv-item__label">{tr("WORKS_MOE_PLAN_PERIOD")}</span>
            <span className="moe-kv-item__val">{planStart} – {planEnd}</span>
          </div>
          <div className="moe-kv-item">
            <span className="moe-kv-item__label">{tr("WORKS_MOE_COMPONENT_CATEGORY")}</span>
            <span className="moe-kv-item__val">{component.category || project.projectType || "—"}</span>
          </div>
        </div>

        <div className="moe-disclaimer" style={{ marginTop: "12px", marginBottom: 0 }}>
          <strong>{tr("WORKS_MOE_GEM_LIMITS_TITLE")}</strong>
          <ul style={{ margin: "6px 0 0", paddingLeft: "18px" }}>
            <li>{tr("WORKS_MOE_LIMIT_DP_DESC")} (≤ ₹{cfg.dpLimit.toLocaleString("en-IN")})</li>
            <li>{tr("WORKS_MOE_LIMIT_L1_DESC")} (&gt; ₹{cfg.dpLimit.toLocaleString("en-IN")} to ₹{cfg.l1Limit.toLocaleString("en-IN")})</li>
            <li>{tr("WORKS_MOE_LIMIT_BID_DESC")} (&gt; ₹{cfg.l1Limit.toLocaleString("en-IN")})</li>
          </ul>
        </div>
      </div>

      {/* Declarative JSON-driven FormBuilder — identical architecture to CreateActionPlan */}
      <FormBuilder
        key={existingRecord?.id || compNumber}
        config={modeOfExecutionForm}
        t={t}
        messages={messages}
        initialValues={initialValues}
        loadOptions={loadOptions}
        validate={validateFn}
        tableRules={modeOfExecutionTableRules}
        onSaveDraft={handleSaveDraft}
        onSubmit={handleSubmit}
        onCancel={handleBack}
        onDirtyChange={setDirty}
        uploadModule="WORKS"
        persistKey={`WORKS_MOE_${tenantId}_${compNumber}`}
        readOnly={status === "SUBMITTED"}
      />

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
