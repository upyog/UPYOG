import React, { useEffect, useMemo, useRef, useState } from "react";
import { useTranslation } from "react-i18next";
import { Link, useLocation } from "react-router-dom";
import { Loader } from "@nudmcdgnpm/digit-ui-react-components";
import "../../../components/form-builder/formBuilder.css";
import "./modeOfExecution.css";

const formatCurrency = (amt) => {
  if (amt == null || amt === "" || Number.isNaN(Number(amt))) return "—";
  return Number(amt).toLocaleString("en-IN", {
    style: "currency",
    currency: "INR",
    maximumFractionDigits: 2,
  });
};

const formatDate = (val) => {
  if (!val) return "—";
  const d = new Date(val);
  if (Number.isNaN(d.getTime())) return String(val);
  return d.toISOString().slice(0, 10);
};

export default function ModeOfExecutionSearch({ parentRoute = "/works-ui/employee/works" }) {
  const { t } = useTranslation();
  const navigate = Digit.Hooks.useCustomNavigate();
  const location = useLocation();
  const tenantId = Digit.ULBService.getCurrentTenantId();
  const projectSelectRef = useRef(null);

  const prefilledApNo = useMemo(() => {
    const params = new URLSearchParams(location.search);
    return (
      params.get("actionPlanNumber") ||
      location.state?.actionPlanNumber ||
      ""
    ).trim();
  }, [location.search, location.state]);

  const { data: mdms, isLoading: mdmsLoading } = Digit.Hooks.works.useModeOfExecutionMdms(tenantId);
  const { data: approvedPlans = [], isLoading: plansLoading } = Digit.Hooks.works.useApprovedActionPlans(tenantId);

  const [apInput, setApInput] = useState(prefilledApNo);
  const [queriedApNo, setQueriedApNo] = useState(prefilledApNo);
  const [selectedProjectId, setSelectedProjectId] = useState("");
  const [projectNameQuery, setProjectNameQuery] = useState("");
  const [selectedFY, setSelectedFY] = useState("");
  const [selectedScheme, setSelectedScheme] = useState("");
  const [apError, setApError] = useState("");
  const [projectError, setProjectError] = useState("");
  const [searchedCriteria, setSearchedCriteria] = useState(null);

  useEffect(() => {
    if (prefilledApNo) {
      setApInput(prefilledApNo);
      setQueriedApNo(prefilledApNo);
      setSelectedProjectId("");
      setProjectNameQuery("");
      setProjectError("");
      setSearchedCriteria(null);
    }
  }, [prefilledApNo]);

  // Fetch full Action Plan using actionPlanNumbers parameter
  const {
    data: fetchedPlan,
    isFetching: planFetching,
    isFetched: planFetched,
  } = Digit.Hooks.works.useActionPlanByNumber(tenantId, queriedApNo);

  // Auto-populate Financial Year, Scheme, and clear stale project selection when Action Plan loads
  useEffect(() => {
    if (!queriedApNo) {
      setSelectedFY("");
      setSelectedScheme("");
      setSelectedProjectId("");
      setProjectNameQuery("");
      return;
    }
    if (fetchedPlan) {
      setSelectedFY(fetchedPlan.financialYear || "");
      setSelectedScheme(fetchedPlan.schemeCode || fetchedPlan.scheme || "");
      const status = String(fetchedPlan.status || fetchedPlan.applicationStatus || "").toUpperCase();
      if (status && status !== "APPROVED") {
        setApError(
          t(
            "WORKS_MOE_ERR_NOT_APPROVED",
            "Only Approved Action Plans are eligible for Mode of Execution."
          )
        );
      } else {
        setApError("");
        if (prefilledApNo && !selectedProjectId && projectSelectRef.current) {
          projectSelectRef.current.focus();
        }
      }
    } else if (planFetched && !planFetching) {
      setSelectedFY("");
      setSelectedScheme("");
      setApError(
        t("WORKS_MOE_ERR_AP_NOT_FOUND", "No Action Plan found for the entered Action Plan Number.")
      );
    }
  }, [fetchedPlan, queriedApNo, planFetched, planFetching, t]);

  const planProjects = useMemo(() => fetchedPlan?.projectDetails || [], [fetchedPlan]);

  const formattedUlb = useMemo(() => {
    if (!tenantId) return "—";
    const code = `TENANT_TENANTS_${tenantId.toUpperCase().replace(/\./g, "_")}`;
    const translated = t(code);
    if (translated && translated !== code) return translated;
    return tenantId.split(".").pop()?.toUpperCase() || tenantId;
  }, [tenantId, t]);

  const triggerPlanFetch = (val) => {
    const trimmed = String(val || "").trim();
    setSelectedProjectId("");
    setProjectNameQuery("");
    setSearchedCriteria(null);
    setApError("");
    setQueriedApNo(trimmed);
  };

  const handlePlanInputChange = (val) => {
    setApInput(val);
    setApError("");
    // If the user picked an exact match from the approved list, fetch immediately via actionPlanNumbers
    if (approvedPlans.some((p) => (p.actionPlanNumber || p.applicationNumber) === val)) {
      triggerPlanFetch(val);
    }
  };

  const handlePlanBlur = () => {
    const trimmed = apInput.trim();
    if (trimmed && trimmed !== queriedApNo) {
      triggerPlanFetch(trimmed);
    }
  };

  const handleProjectChange = (projId) => {
    setSelectedProjectId(projId);
    setProjectError("");
    const proj = planProjects.find((p) => p.projectId === projId);
    setProjectNameQuery(proj?.projectName || "");
    const resolvedScheme =
      proj?.schemeCode ||
      proj?.scheme ||
      fetchedPlan?.schemeCode ||
      fetchedPlan?.scheme ||
      "";
    if (resolvedScheme) {
      setSelectedScheme(resolvedScheme);
    }
  };

  const handleSearch = (e) => {
    e?.preventDefault();
    const trimmed = apInput.trim();
    let hasErr = false;
    if (!trimmed) {
      setApError(t("WORKS_MOE_ERR_SELECT_AP", "Please enter or select an Approved Action Plan."));
      hasErr = true;
    } else {
      setApError("");
    }
    if (!selectedProjectId) {
      setProjectError(t("WORKS_MOE_ERR_SELECT_PROJECT", "Please select a Project ID."));
      hasErr = true;
    } else {
      setProjectError("");
    }
    if (trimmed && trimmed !== queriedApNo) {
      setQueriedApNo(trimmed);
    }
    if (hasErr) return;
    setSearchedCriteria({
      apNo: trimmed,
      projectId: selectedProjectId,
      projectName: projectNameQuery.trim().toLowerCase(),
    });
  };

  const handleReset = () => {
    setApInput("");
    setQueriedApNo("");
    setSelectedProjectId("");
    setProjectNameQuery("");
    setSelectedFY("");
    setSelectedScheme("");
    setApError("");
    setProjectError("");
    setSearchedCriteria(null);
  };

  const searchedPlan = useMemo(() => {
    if (!searchedCriteria || !fetchedPlan) return null;
    const status = String(fetchedPlan.status || fetchedPlan.applicationStatus || "").toUpperCase();
    if (status && status !== "APPROVED") return null;
    return fetchedPlan;
  }, [fetchedPlan, searchedCriteria]);

  const filteredProjects = useMemo(() => {
    if (!searchedPlan) return [];
    let list = searchedPlan.projectDetails || [];
    if (searchedCriteria?.projectId) {
      list = list.filter((p) => p.projectId === searchedCriteria.projectId);
    } else if (searchedCriteria?.projectName) {
      list = list.filter((p) =>
        String(p.projectName || "")
          .toLowerCase()
          .includes(searchedCriteria.projectName)
      );
    }
    return list;
  }, [searchedPlan, searchedCriteria]);

  const componentRows = useMemo(() => {
    const rows = [];
    filteredProjects.forEach((proj) => {
      (proj.components || []).forEach((comp) => {
        rows.push({
          project: proj,
          component: comp,
          compId: comp.componentNumber || comp.id,
          isActiveProcurement: Boolean(comp.activeProcurement || comp.hasActiveProcurement),
        });
      });
    });
    return rows;
  }, [filteredProjects]);

  const componentNumbersCsv = useMemo(
    () => componentRows.map((r) => r.compId).filter(Boolean).join(","),
    [componentRows]
  );

  const projectIdsCsv = useMemo(
    () =>
      [...new Set(componentRows.map((r) => r.project?.projectId).filter(Boolean))].join(","),
    [componentRows]
  );

  const { data: existingMoes = [] } = Digit.Hooks.works.useSearchModeOfExecution(
    tenantId,
    {
      componentNumbers: componentNumbersCsv,
      withChildren: true,
      ...(projectIdsCsv ? { projectIds: projectIdsCsv } : {}),
    },
    { enabled: Boolean(tenantId && componentNumbersCsv) }
  );

  const moeByComponent = useMemo(() => {
    const map = {};
    existingMoes.forEach((m) => {
      if (m?.componentNumber) map[m.componentNumber] = m;
      if (m?.componentId) map[m.componentId] = m;
    });
    return map;
  }, [existingMoes]);

  const planPeriod = useMemo(() => {
    if (!searchedPlan) return "—";
    const projects = searchedPlan.projectDetails || [];
    const starts = projects.map((p) => p.startDate).filter(Boolean);
    const ends = projects.map((p) => p.endDate).filter(Boolean);
    if (!starts.length || !ends.length) return searchedPlan.financialYear || "—";
    return `${formatDate(Math.min(...starts))} to ${formatDate(Math.max(...ends))}`;
  }, [searchedPlan]);

  const handleTakeAction = (row) => {
    const compKey = encodeURIComponent(row.compId || row.component?.id || "component");
    const existingMoe = moeByComponent[row.compId] || moeByComponent[row.component?.id] || null;
    navigate(`${parentRoute}/mode-of-execution/${compKey}`, {
      state: {
        actionPlan: searchedPlan,
        project: row.project,
        component: row.component,
        existingMoe,
      },
    });
  };

  const handleViewModeOfExecution = (row, existingMoe) => {
    const compKey = encodeURIComponent(row.compId || row.component?.id || "component");
    const projId = row.project?.projectId || existingMoe?.projectId || "";
    const qs = projId ? `?projectIds=${encodeURIComponent(projId)}` : "";
    navigate(`${parentRoute}/mode-of-execution/details/${compKey}${qs}`, {
      state: {
        modeOfExecution: existingMoe,
        actionPlan: searchedPlan,
        project: row.project,
        component: row.component,
      },
    });
  };

  if (mdmsLoading || plansLoading) {
    return (
      <div className="cap-page" style={{ display: "grid", placeItems: "center", minHeight: 320 }}>
        <Loader />
      </div>
    );
  }

  return (
    <div className="cap-page">
      {/* Top Breadcrumb & Context Bar (same as CreateActionPlan) */}
      <div className="cap-topbar">
        <div className="cap-topbar__left">
          <button
            type="button"
            className="cap-back-btn"
            onClick={() => navigate(`${parentRoute}/inbox`)}
          >
            <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2.2" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
              <line x1="19" y1="12" x2="5" y2="12" />
              <polyline points="12 19 5 12 12 5" />
            </svg>
            <span>{t("CS_COMMON_BACK", "Back")}</span>
          </button>

          <nav className="cap-breadcrumbs" aria-label="Breadcrumb">
            <Link to="/works-ui/employee" className="cap-breadcrumb-link">
              {t("ES_COMMON_HOME", "Home")}
            </Link>
            <span className="cap-breadcrumb-sep" aria-hidden="true">/</span>
            <Link to={`${parentRoute}/inbox`} className="cap-breadcrumb-link">
              {t("ACTION_TEST_WORKS", "Works Management")}
            </Link>
            <span className="cap-breadcrumb-sep" aria-hidden="true">/</span>
            <span className="cap-breadcrumb-current" aria-current="page">
              {t("WORKS_MODE_OF_EXECUTION", "Mode of Execution")}
            </span>
          </nav>
        </div>

        <div className="cap-topbar__right">
          <span className="cap-meta-pill" title={tenantId}>
            <span>{t("WORKS_AP_ULB", "ULB")}: <strong>{formattedUlb}</strong></span>
          </span>
        </div>
      </div>

      {/* Hero Header */}
      <div className="fb" style={{ width: "100%" }}>
        <div className="fb-hero">
          <div className="fb-head">
            <h1 className="fb-title">{t("WORKS_MOE_SEARCH_TITLE", "Mode of Execution – Search")}</h1>
          </div>
          <p style={{ margin: "6px 0 0", fontSize: "13.5px", color: "#475569" }}>
            {t(
              "WORKS_MOE_SEARCH_INFO",
              "Fill the mandatory fields and click Search. The details of the selected Action Plan are shown along with its components. Click Take Action against a component to select its Mode of Execution."
            )}
          </p>
        </div>

        {/* Search Form Card */}
        <form className="moe-card" onSubmit={handleSearch} noValidate>
          <div className="fb-grid" style={{ "--fb-cols": 2 }}>
            <div className={`fb-field ${apError ? "has-error" : ""}`}>
              <label className="fb-label" htmlFor="moe-ap-id">
                {t("WORKS_AP_ACTION_ID", "Action Plan ID")}
                <span className="fb-req"> *</span>
              </label>
              <input
                id="moe-ap-id"
                type="text"
                list="moe-approved-ap-list"
                className="fb-input"
                placeholder={t("WORKS_MOE_SELECT_APPROVED_AP", "Enter or select Approved Action Plan Number")}
                value={apInput}
                onChange={(e) => handlePlanInputChange(e.target.value)}
                onBlur={handlePlanBlur}
              />
              <datalist id="moe-approved-ap-list">
                {approvedPlans.map((plan) => {
                  const apId = plan.actionPlanNumber || plan.applicationNumber;
                  return (
                    <option key={apId} value={apId}>
                      {apId} ({plan.financialYear})
                    </option>
                  );
                })}
              </datalist>
              <p className="fb-hint">
                {planFetching
                  ? t("WORKS_MOE_FETCHING_AP", "Fetching Action Plan details...")
                  : t("WORKS_MOE_APPROVED_AP_HINT", "Enter or pick an Approved Action Plan Number to populate fields.")}
              </p>
              {apError && <p className="fb-error" role="alert">{apError}</p>}
            </div>

            <div className={`fb-field ${projectError ? "has-error" : ""}`}>
              <label className="fb-label" htmlFor="moe-proj-id">
                {t("WORKS_AP_PROJECT_ID", "Project ID")}
                <span className="fb-req"> *</span>
              </label>
              <div className="fb-select-wrap">
                <select
                  ref={projectSelectRef}
                  id="moe-proj-id"
                  className="fb-input fb-select"
                  value={selectedProjectId}
                  disabled={!fetchedPlan}
                  required
                  onChange={(e) => handleProjectChange(e.target.value)}
                >
                  <option value="">-- {t("WORKS_MOE_SELECT_PROJECT_ID", "Select Project ID")} --</option>
                  {planProjects.map((pr) => (
                    <option key={pr.projectId} value={pr.projectId}>
                      {pr.projectId} – {pr.projectName}
                    </option>
                  ))}
                </select>
              </div>
              <p className="fb-hint">
                {prefilledApNo && fetchedPlan && !selectedProjectId
                  ? t("WORKS_MOE_SELECT_PROJECT_PROMPT", "Action Plan loaded. Please select a Project ID to continue.")
                  : t("WORKS_MOE_PROJ_DEPENDS_HINT", "Depends on the selected Action Plan.")}
              </p>
              {projectError && <p className="fb-error" role="alert">{projectError}</p>}
            </div>

            <div className="fb-field">
              <label className="fb-label" htmlFor="moe-proj-name">
                {t("WORKS_AP_PROJECT_NAME", "Project Name")}
              </label>
              <input
                id="moe-proj-name"
                type="text"
                className="fb-input"
                placeholder={t("WORKS_MOE_PROJ_NAME_PLACEHOLDER", "Auto-filled on Project ID, or type to search")}
                value={projectNameQuery}
                onChange={(e) => setProjectNameQuery(e.target.value)}
              />
            </div>

            <div className="fb-field">
              <label className="fb-label" htmlFor="moe-fy">
                {t("WORKS_AP_FINANCIAL_YEAR", "Financial Year")}
                <span className="fb-req"> *</span>
              </label>
              <div className="fb-select-wrap">
                <select
                  id="moe-fy"
                  className="fb-input fb-select"
                  value={selectedFY}
                  disabled
                  onChange={(e) => setSelectedFY(e.target.value)}
                >
                  <option value="">-- {t("WORKS_MOE_FY_AUTO_HINT", "Auto-filled from the selected plan")} --</option>
                  {(mdms?.financialYears || []).map((fy) => (
                    <option key={fy.code} value={fy.code}>
                      {fy.name || fy.code}
                    </option>
                  ))}
                </select>
              </div>
              <p className="fb-hint">{t("WORKS_MOE_FY_AUTO_HINT", "Auto-filled from the selected plan")}</p>
            </div>

            <div className="fb-field">
              <label className="fb-label" htmlFor="moe-scheme">
                {t("WORKS_AP_SCHEME", "Scheme")}
              </label>
              <div className="fb-select-wrap">
                <select
                  id="moe-scheme"
                  className="fb-input fb-select"
                  value={selectedScheme}
                  disabled
                  onChange={(e) => setSelectedScheme(e.target.value)}
                >
                  <option value="">-- {t("WORKS_MOE_SCHEME_AUTO_HINT", "Auto-filled from the selected plan")} --</option>
                  {(mdms?.schemes || []).map((s) => (
                    <option key={s.code} value={s.code}>
                      {t(`WORKS_SCHEME_${s.code}`, s.name || s.code)}
                    </option>
                  ))}
                  {selectedScheme &&
                    !(mdms?.schemes || []).some((s) => s.code === selectedScheme) && (
                      <option value={selectedScheme}>
                        {t(
                          `WORKS_SCHEME_${selectedScheme}`,
                          String(selectedScheme)
                            .replace(/_/g, " ")
                            .replace(/\b\w/g, (c) => c.toUpperCase())
                        )}
                      </option>
                    )}
                </select>
              </div>
              <p className="fb-hint">{t("WORKS_MOE_SCHEME_AUTO_HINT", "Auto-filled from the selected plan")}</p>
            </div>
          </div>

          <div style={{ display: "flex", gap: "10px", marginTop: "20px", flexWrap: "wrap" }}>
            <button type="submit" className="fb-btn fb-btn--primary">
              {t("ES_COMMON_SEARCH", "Search")}
            </button>
            <button type="button" className="fb-btn fb-btn--ghost" onClick={handleReset}>
              {t("ES_COMMON_CLEAR_SEARCH", "Reset")}
            </button>
          </div>
        </form>

        {/* Action Plan Details & Components Table */}
        {searchedPlan && (
          <div className="moe-card">
            <div className="moe-sub-header">
              {t("WORKS_MOE_ACTION_PLAN_DETAILS", "Action Plan Details")}
            </div>
            <div className="moe-kv-grid">
              <div className="moe-kv-item">
                <span className="moe-kv-item__label">{t("WORKS_AP_ACTION_ID", "Action Plan ID")}</span>
                <span className="moe-kv-item__val">{searchedPlan.actionPlanNumber || searchedPlan.applicationNumber}</span>
              </div>
              <div className="moe-kv-item">
                <span className="moe-kv-item__label">{t("WORKS_AP_FINANCIAL_YEAR", "Financial Year")}</span>
                <span className="moe-kv-item__val">{searchedPlan.financialYear || "—"}</span>
              </div>
              <div className="moe-kv-item">
                <span className="moe-kv-item__label">{t("WORKS_MOE_PLAN_PERIOD", "Plan Period")}</span>
                <span className="moe-kv-item__val">{planPeriod}</span>
              </div>
              <div className="moe-kv-item">
                <span className="moe-kv-item__label">{t("WORKS_AP_SCHEME", "Scheme")}</span>
                <span className="moe-kv-item__val">
                  {searchedPlan.schemeCode ? t(`WORKS_SCHEME_${searchedPlan.schemeCode}`, searchedPlan.schemeCode) : "—"}
                </span>
              </div>
              <div className="moe-kv-item">
                <span className="moe-kv-item__label">{t("WORKS_INBOX_STATUS", "Status")}</span>
                <span className="moe-kv-item__val">{t(`WF_WORKS_${searchedPlan.status || "APPROVED"}`, "Approved")}</span>
              </div>
              <div className="moe-kv-item">
                <span className="moe-kv-item__label">{t("WORKS_AP_APPROVED_AMOUNT", "Approved Amount")}</span>
                <span className="moe-kv-item__val">{formatCurrency(searchedPlan.approvedAmount)}</span>
              </div>
            </div>

            <div className="moe-sub-header" style={{ marginTop: "24px" }}>
              {t("WORKS_MOE_COMPONENTS_OF_PLAN", "Components of the Plan")}
            </div>

            <div className="moe-table-wrap">
              <table className="moe-table">
                <thead>
                  <tr>
                    <th>{t("WORKS_MOE_COMPONENT_ID", "Component ID")}</th>
                    <th>{t("WORKS_MOE_COMPONENT_NAME", "Component Name")}</th>
                    <th>{t("WORKS_MOE_COMPONENT_CATEGORY", "Category")}</th>
                    <th>{t("WORKS_AP_PROJECT_ID", "Project ID")}</th>
                    <th style={{ textAlign: "right" }}>{t("WORKS_MOE_APPROVED_AMOUNT", "Approved Amount")}</th>
                    <th>{t("WORKS_INBOX_STATUS", "Status")}</th>
                    <th>{t("WORKS_MOE_TAKE_ACTION", "Take Action")}</th>
                  </tr>
                </thead>
                <tbody>
                  {componentRows.length > 0 ? (
                    componentRows.map((row) => {
                      const existing =
                        moeByComponent[row.compId] || moeByComponent[row.component?.id] || null;
                      const isExistingSubmitted = Boolean(
                        existing &&
                          existing.isActive !== false &&
                          (existing.declarationAccepted ||
                            String(existing.status || "").toUpperCase() === "SUBMITTED" ||
                            String(existing.status || "").toUpperCase() === "APPROVED")
                      );
                      const isExistingDraft = Boolean(
                        existing && existing.isActive !== false && !isExistingSubmitted
                      );
                      const isIneligible = row.isActiveProcurement || isExistingSubmitted;

                      return (
                        <tr key={row.compId}>
                          <td style={{ fontWeight: 600 }}>{row.compId}</td>
                          <td>{row.component.componentName || "—"}</td>
                          <td>
                            {[row.component.category, row.component.subCategory]
                              .filter(Boolean)
                              .join(" / ") || "—"}
                          </td>
                          <td>{row.project.projectId || "—"}</td>
                          <td style={{ textAlign: "right", fontWeight: 600 }}>
                            {formatCurrency(row.component.approvedAmount)}
                          </td>
                          <td>
                            {isIneligible ? (
                              <span className="moe-flag moe-flag--ok">
                                {existing?.applicationNumber
                                  ? `${t("WORKS_MOE_ACTIVE_PROCUREMENT", "Active procurement – not eligible")} (${existing.applicationNumber})`
                                  : t("WORKS_MOE_ACTIVE_PROCUREMENT", "Active procurement – not eligible")}
                              </span>
                            ) : isExistingDraft ? (
                              <span className="moe-flag moe-flag--warn">
                                {`${t("WORKS_MOE_STATUS_DRAFT", "Draft")}${
                                  existing?.applicationNumber ? ` (${existing.applicationNumber})` : ""
                                }`}
                              </span>
                            ) : (
                              <span className="moe-flag moe-flag--l1">
                                {t("WORKS_MOE_ELIGIBLE", "Eligible")}
                              </span>
                            )}
                          </td>
                          <td>
                            {isIneligible ? (
                              <button
                                type="button"
                                className="fb-btn fb-btn--primary fb-btn--sm"
                                onClick={() => handleViewModeOfExecution(row, existing)}
                              >
                                {t("WORKS_MOE_VIEW_DETAILS", "View Mode of Execution")}
                              </button>
                            ) : (
                              <button
                                type="button"
                                className="fb-btn fb-btn--primary fb-btn--sm"
                                onClick={() => handleTakeAction(row)}
                              >
                                {t("WORKS_MOE_TAKE_ACTION", "Take Action")}
                              </button>
                            )}
                          </td>
                        </tr>
                      );
                    })
                  ) : (
                    <tr>
                      <td colSpan={7} style={{ textAlign: "center", color: "#64748b", padding: "24px" }}>
                        {t("WORKS_MOE_NO_COMPONENTS_FOUND", "No components found for the search criteria.")}
                      </td>
                    </tr>
                  )}
                </tbody>
              </table>
            </div>

            <p className="fb-hint" style={{ marginTop: "8px" }}>
              {t(
                "WORKS_MOE_ELIGIBLE_HINT",
                "Only published components of approved Action Plans with no active procurement are eligible."
              )}
            </p>
          </div>
        )}
      </div>
    </div>
  );
}
