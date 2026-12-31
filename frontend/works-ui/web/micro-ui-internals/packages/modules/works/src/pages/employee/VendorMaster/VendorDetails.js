import React, { useState } from "react";
import { useTranslation } from "react-i18next";
import { useParams } from "react-router-dom";
import { Loader, Toast } from "@nudmcdgnpm/digit-ui-react-components";
import VendorMasterTopBar from "./VendorMasterTopBar";
import {
  ChangeStatusModal,
  VendorDetailGrid,
  VendorHistoryTimeline,
  approvalPillClass,
  statusPillClass,
} from "./VendorModals";

export default function VendorDetails({ parentRoute = "/works-ui/employee/works" }) {
  const { t } = useTranslation();
  const navigate = Digit.Hooks.useCustomNavigate();
  const { code: rawCode } = useParams();
  const decodedCode = rawCode ? decodeURIComponent(rawCode) : "";
  const tenantId = Digit.ULBService.getCurrentTenantId();

  const ctx = Digit.Hooks.works.useVendorMasterContext();
  const { data: approvals = [] } = Digit.Hooks.works.useVendorApprovals(tenantId);
  const { data: vendor, isLoading } = Digit.Hooks.works.useVendorByCode(tenantId, decodedCode);
  const { mutateAsync: changeStatus, isPending: statusBusy } =
    Digit.Hooks.works.useChangeVendorStatus(tenantId);

  const [showStatusModal, setShowStatusModal] = useState(false);
  const [toast, setToast] = useState(null);

  const showToast = (label, isError = false) => {
    setToast({ label, isError });
    setTimeout(() => setToast(null), 4000);
  };

  const handleStatusSave = async (payload) => {
    await changeStatus(payload);
    setShowStatusModal(false);
    showToast("Status updated");
  };

  return (
    <div className="cap-page">
      <VendorMasterTopBar
        parentRoute={parentRoute}
        activeTab="details"
        breadcrumbCurrent={`${t("WORKS_VM_DETAILS_TITLE", "View Vendor")} – ${decodedCode}`}
        backTo={`${parentRoute}/vendor-master`}
        ctx={ctx}
        pendingCount={approvals.length}
      />

      {isLoading ? (
        <div className="moe-card" style={{ display: "grid", placeItems: "center", minHeight: 240 }}>
          <Loader />
        </div>
      ) : !vendor ? (
        <div className="moe-card">
          <div className="vm-empty">Vendor &ldquo;{decodedCode}&rdquo; not found.</div>
        </div>
      ) : (
        <div className="moe-card">
          <div className="vm-tools">
            <h2 style={{ display: "flex", alignItems: "center", gap: 8, flexWrap: "wrap" }}>
              <span>
                {t("WORKS_VM_DETAILS_TITLE", "View Vendor")} – {vendor.code}
              </span>
              <span className={`vm-pill ${statusPillClass(vendor.status)}`}>{vendor.status}</span>
              <span className={`vm-pill ${approvalPillClass(vendor.approval)}`}>
                {vendor.approval}
              </span>
            </h2>

            <div className="vm-actions vm-noprint">
              {ctx.isMaker && (
                <button
                  type="button"
                  className="vm-btn vm-btn--primary vm-btn--sm"
                  disabled={vendor.approval === "Pending Approval"}
                  title={
                    vendor.approval === "Pending Approval"
                      ? "Awaiting approval"
                      : "Modify vendor"
                  }
                  onClick={() =>
                    navigate(
                      `${parentRoute}/vendor-master/modify/${encodeURIComponent(vendor.code)}`
                    )
                  }
                >
                  Modify
                </button>
              )}
              {ctx.isAdmin && (
                <button
                  type="button"
                  className="vm-btn vm-btn--sm"
                  onClick={() => setShowStatusModal(true)}
                >
                  Change Status
                </button>
              )}
              <button
                type="button"
                className="vm-btn vm-btn--sm"
                onClick={() => window.print()}
              >
                Print
              </button>
            </div>
          </div>

          {!ctx.canUnmask && (
            <div className="moe-banner moe-banner--info">
              Sensitive values (GST/TIN, PAN, bank details) are masked for your role.
            </div>
          )}

          {vendor.approval === "Pending Approval" &&
            Object.keys(vendor.pending || {}).length > 0 && (
              <div className="moe-banner moe-banner--warn">
                Showing last <b>approved</b> details. A change is awaiting approval.
              </div>
            )}

          <VendorDetailGrid vendor={vendor} canUnmask={ctx.canUnmask} />

          <h4 className="moe-sub-header">Approval History</h4>
          <VendorHistoryTimeline history={vendor.history} />
        </div>
      )}

      {showStatusModal && vendor && (
        <ChangeStatusModal
          vendor={vendor}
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
