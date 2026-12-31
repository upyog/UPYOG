import React, { useState } from "react";
import { useTranslation } from "react-i18next";
import { Loader, Toast } from "@nudmcdgnpm/digit-ui-react-components";
import VendorMasterTopBar from "./VendorMasterTopBar";
import { approvalPillClass, statusPillClass } from "./VendorModals";

export default function VendorSearch({ parentRoute = "/works-ui/employee/works" }) {
  const { t } = useTranslation();
  const navigate = Digit.Hooks.useCustomNavigate();
  const tenantId = Digit.ULBService.getCurrentTenantId();

  const ctx = Digit.Hooks.works.useVendorMasterContext();
  const { maskVendorField } = Digit.Hooks.works;

  const [vtype, setVtype] = useState("Contractor");
  const [name, setName] = useState("");
  const [code, setCode] = useState("");
  const [submittedFilters, setSubmittedFilters] = useState(null);
  const [toast, setToast] = useState(null);

  const { data: approvals = [] } = Digit.Hooks.works.useVendorApprovals(tenantId);
  const {
    data: results = [],
    isLoading,
  } = Digit.Hooks.works.useVendorSearch(tenantId, submittedFilters || {}, {
    enabled: Boolean(submittedFilters),
  });

  const showToast = (label, isError = false) => {
    setToast({ label, isError });
    setTimeout(() => setToast(null), 4000);
  };

  const handleSearch = (e) => {
    if (e) e.preventDefault();
    setSubmittedFilters({ vtype, name: name.trim(), code: code.trim() });
  };

  const handleClear = () => {
    setName("");
    setCode("");
    setSubmittedFilters(null);
  };

  const handleDownloadCsv = () => {
    if (!results.length) return;
    const headers = [
      "Code",
      "Name",
      "Type",
      "GST/TIN No",
      "GST State/UT",
      "Status",
      "Approval",
      "Created On",
      "Last Updated",
    ];
    const rows = results.map((v) => [
      v.code,
      v.name,
      v.vtype,
      maskVendorField("gstin", v.gstin, ctx.canUnmask),
      v.gstState,
      v.status,
      v.approval,
      v.created,
      v.updated,
    ]);
    const csv = [headers, ...rows]
      .map((r) => r.map((x) => `"${String(x ?? "").replace(/"/g, '""')}"`).join(","))
      .join("\n");
    const blob = new Blob([csv], { type: "text/csv;charset=utf-8;" });
    const url = URL.createObjectURL(blob);
    const a = document.createElement("a");
    a.href = url;
    a.download = "vendors.csv";
    a.click();
    URL.revokeObjectURL(url);
    showToast(
      ctx.canUnmask
        ? "Downloaded vendor list"
        : "Downloaded – sensitive values masked for your role"
    );
  };

  return (
    <div className="cap-page">
      <VendorMasterTopBar
        parentRoute={parentRoute}
        activeTab="search"
        breadcrumbCurrent={t("WORKS_VM_SEARCH_TITLE", "Search Vendor")}
        ctx={ctx}
        pendingCount={approvals.length}
      />

      <div className="moe-card vm-searchbar-card">
        <div className="vm-tools" style={{ marginBottom: 6 }}>
          <h2>{t("WORKS_VM_SEARCH_TITLE", "Search Vendor")}</h2>
          {ctx.isMaker && (
            <button
              type="button"
              className="vm-btn vm-btn--primary vm-btn--sm"
              onClick={() => navigate(`${parentRoute}/vendor-master/create`)}
            >
              + {t("WORKS_VM_TAB_CREATE", "Create Vendor")}
            </button>
          )}
        </div>
        <p style={{ margin: "0 0 14px", color: "#64748b", fontSize: 13 }}>
          {t(
            "WORKS_VM_SEARCH_SUBTITLE",
            "Search by Type, Name or Code. Leaving Name and Code blank lists all vendors of the selected type for the ULB."
          )}
        </p>

        <form className="vm-searchbar" onSubmit={handleSearch}>
          <div className="vm-fld">
            <label htmlFor="vm-s-type">
              {t("WORKS_VM_VTYPE", "Vendor Type")} <span className="vm-req">*</span>
            </label>
            <select
              id="vm-s-type"
              className="vm-select"
              value={vtype}
              onChange={(e) => setVtype(e.target.value)}
            >
              <option value="Contractor">Contractor</option>
              <option value="Supplier">Supplier</option>
            </select>
          </div>

          <div className="vm-fld">
            <label htmlFor="vm-s-name">{t("WORKS_VM_NAME", "Name")}</label>
            <input
              id="vm-s-name"
              type="text"
              className="vm-input"
              placeholder="Registered name"
              value={name}
              onChange={(e) => setName(e.target.value)}
            />
          </div>

          <div className="vm-fld">
            <label htmlFor="vm-s-code">{t("WORKS_VM_CODE", "Code")}</label>
            <input
              id="vm-s-code"
              type="text"
              className="vm-input"
              placeholder="Vendor code"
              value={code}
              onChange={(e) => setCode(e.target.value)}
            />
          </div>

          <div className="vm-actions">
            <button type="button" className="vm-btn" onClick={handleClear}>
              Clear
            </button>
            <button type="submit" className="vm-btn vm-btn--primary">
              Search
            </button>
          </div>
        </form>
      </div>

      {submittedFilters && (
        <div className="moe-card">
          <div className="vm-tools">
            <h2>Search Results ({results.length})</h2>
            <div className="vm-actions vm-noprint">
              <button
                type="button"
                className="vm-btn vm-btn--sm"
                onClick={handleDownloadCsv}
                disabled={!results.length}
              >
                Download CSV
              </button>
              <button
                type="button"
                className="vm-btn vm-btn--sm"
                onClick={() => window.print()}
                disabled={!results.length}
              >
                Print
              </button>
            </div>
          </div>

          {isLoading ? (
            <Loader />
          ) : !results.length ? (
            <div className="vm-empty">No records found</div>
          ) : (
            <div className="vm-tblwrap">
              <table className="vm-table">
                <thead>
                  <tr>
                    <th>Code</th>
                    <th>Name</th>
                    <th>Type</th>
                    <th>GST/TIN No</th>
                    <th>GST State/UT</th>
                    <th>Status</th>
                    <th>Approval</th>
                    <th>Created On</th>
                    <th>Last Updated</th>
                    <th className="vm-noprint">Actions</th>
                  </tr>
                </thead>
                <tbody>
                  {results.map((v) => (
                    <tr key={v.code}>
                      <td>{v.code}</td>
                      <td>{v.name}</td>
                      <td>{v.vtype}</td>
                      <td>{maskVendorField("gstin", v.gstin, ctx.canUnmask)}</td>
                      <td>{v.gstState}</td>
                      <td>
                        <span className={`vm-pill ${statusPillClass(v.status)}`}>
                          {v.status}
                        </span>
                      </td>
                      <td>
                        <span className={`vm-pill ${approvalPillClass(v.approval)}`}>
                          {v.approval}
                        </span>
                      </td>
                      <td>{v.created}</td>
                      <td>{v.updated}</td>
                      <td className="vm-noprint" style={{ whiteSpace: "nowrap" }}>
                        <div className="vm-actions">
                          <button
                            type="button"
                            className="vm-btn vm-btn--sm"
                            onClick={() =>
                              navigate(
                                `${parentRoute}/vendor-master/details/${encodeURIComponent(v.code)}`
                              )
                            }
                          >
                            View
                          </button>
                          {ctx.isMaker && (
                            <button
                              type="button"
                              className="vm-btn vm-btn--primary vm-btn--sm"
                              disabled={v.approval === "Pending Approval"}
                              title={
                                v.approval === "Pending Approval"
                                  ? "Awaiting approval"
                                  : "Modify vendor"
                              }
                              onClick={() =>
                                navigate(
                                  `${parentRoute}/vendor-master/modify/${encodeURIComponent(v.code)}`
                                )
                              }
                            >
                              Modify
                            </button>
                          )}
                        </div>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </div>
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
