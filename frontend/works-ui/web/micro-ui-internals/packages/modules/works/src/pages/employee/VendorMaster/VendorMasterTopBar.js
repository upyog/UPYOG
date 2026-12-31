import React, { useMemo } from "react";
import { useTranslation } from "react-i18next";
import { Link } from "react-router-dom";
import "../../../components/form-builder/formBuilder.css";
import "../ModeOfExecution/modeOfExecution.css";
import "./vendorMaster.css";

export default function VendorMasterTopBar({
  parentRoute = "/works-ui/employee/works",
  activeTab = "search", // "search" | "create" | "approvals" | "details" | "edit"
  breadcrumbCurrent,
  backTo,
  backLabel,
  onBack,
  ctx,
  pendingCount = 0,
}) {
  const { t } = useTranslation();
  const navigate = Digit.Hooks.useCustomNavigate();
  const tenantId = Digit.ULBService.getCurrentTenantId();

  const formattedUlb = useMemo(() => {
    if (!tenantId) return "—";
    const code = `TENANT_TENANTS_${tenantId.toUpperCase().replace(/\./g, "_")}`;
    const translated = t(code);
    if (translated && translated !== code) return translated;
    return tenantId.split(".").pop()?.toUpperCase() || tenantId;
  }, [tenantId, t]);

  const handleBack = () => {
    if (onBack) {
      onBack();
      return;
    }
    navigate(backTo || `${parentRoute}/inbox`);
  };

  return (
    <>
      <div className="cap-topbar">
        <div className="cap-topbar__left">
          <button
            type="button"
            className="cap-back-btn"
            onClick={handleBack}
            aria-label={backLabel || t("CS_COMMON_BACK", "Back")}
          >
            <svg
              width="16"
              height="16"
              viewBox="0 0 24 24"
              fill="none"
              stroke="currentColor"
              strokeWidth="2.2"
              strokeLinecap="round"
              strokeLinejoin="round"
              aria-hidden="true"
            >
              <line x1="19" y1="12" x2="5" y2="12" />
              <polyline points="12 19 5 12 12 5" />
            </svg>
            <span>{backLabel || t("CS_COMMON_BACK", "Back")}</span>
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
            <Link to={`${parentRoute}/vendor-master`} className="cap-breadcrumb-link">
              {t("WORKS_VM_TITLE", "Vendor Master")}
            </Link>
            {breadcrumbCurrent && (
              <>
                <span className="cap-breadcrumb-sep" aria-hidden="true">/</span>
                <span className="cap-breadcrumb-current" aria-current="page">
                  {breadcrumbCurrent}
                </span>
              </>
            )}
          </nav>
        </div>

        <div className="cap-topbar__right">
          <span className="cap-meta-pill" title={tenantId}>
            <svg
              width="14"
              height="14"
              viewBox="0 0 24 24"
              fill="none"
              stroke="currentColor"
              strokeWidth="2"
              strokeLinecap="round"
              strokeLinejoin="round"
              aria-hidden="true"
            >
              <path d="M3 21h18" />
              <path d="M5 21V7l8-4v18" />
              <path d="M19 21V11l-6-4" />
            </svg>
            <span>
              {t("WORKS_AP_ULB", "ULB")}: <strong>{formattedUlb}</strong>
            </span>
          </span>
        </div>
      </div>

      {/* Sub-navigation */}
      <div className="vm-subnav">
        <div className="vm-tabs" role="navigation" aria-label="Vendor Master sections">
          {ctx?.isMaker && (
            <Link
              to={`${parentRoute}/vendor-master/create`}
              className={`vm-tab ${activeTab === "create" ? "is-active" : ""}`}
            >
              {t("WORKS_VM_TAB_CREATE", "Create Vendor")}
            </Link>
          )}
          <Link
            to={`${parentRoute}/vendor-master`}
            className={`vm-tab ${activeTab === "search" || activeTab === "details" || activeTab === "edit" ? "is-active" : ""}`}
          >
            {t("WORKS_VM_TAB_SEARCH", "Search · View · Modify")}
          </Link>
        </div>
      </div>
    </>
  );
}
