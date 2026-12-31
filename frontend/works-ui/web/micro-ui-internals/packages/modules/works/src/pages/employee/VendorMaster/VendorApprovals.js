import React, { useState } from "react";
import { useTranslation } from "react-i18next";
import { Loader, Toast } from "@nudmcdgnpm/digit-ui-react-components";
import VendorMasterTopBar from "./VendorMasterTopBar";
import { VendorReviewModal } from "./VendorModals";
import "../ModeOfExecution/modeOfExecution.css";
import "./vendorMaster.css";

export function VendorApprovalsPanel() {
  const { t } = useTranslation();
  const tenantId = Digit.ULBService.getCurrentTenantId();

  const ctx = Digit.Hooks.works.useVendorMasterContext();
  const { getEffectiveVendor } = Digit.Hooks.works;

  const { data: approvals = [], isLoading } = Digit.Hooks.works.useVendorApprovals(tenantId);
  const { mutateAsync: approveVendor, isPending: approving } =
    Digit.Hooks.works.useApproveVendor(tenantId);
  const { mutateAsync: rejectVendor, isPending: rejecting } =
    Digit.Hooks.works.useRejectVendor(tenantId);

  const [reviewVendor, setReviewVendor] = useState(null);
  const [toast, setToast] = useState(null);

  const showToast = (label, isError = false) => {
    setToast({ label, isError });
    setTimeout(() => setToast(null), 4200);
  };

  const handleApprove = async ({ code, remark }) => {
    await approveVendor({ code, remark });
    setReviewVendor(null);
    showToast(
      ctx.isFAIntegrated
        ? "Approved – vendor reflected in F&A"
        : "Approved – vendor available to downstream modules"
    );
  };

  const handleReject = async ({ code, remark }) => {
    await rejectVendor({ code, remark });
    setReviewVendor(null);
    showToast("Rejected and returned to the initiator", true);
  };

  return (
    <>
      <div className="moe-card">
        <h2 style={{ margin: "0 0 6px", fontSize: 17, color: "#0b4f8a" }}>
          {t("WORKS_VM_APPROVALS_TITLE", "Vendor Approval Inbox")}
        </h2>
        <p style={{ margin: "0 0 14px", color: "#64748b", fontSize: 13 }}>
          {t(
            "WORKS_VM_APPROVALS_SUBTITLE",
            "All Create and Modify requests need approval. A new vendor is unavailable to other modules until approved; for a Modify, the last approved details stay in force."
          )}
        </p>

        {!ctx.isApprover && (
          <div className="moe-banner moe-banner--warn">
            You are viewing vendor approvals read-only. Only a <b>Verifier / Approver</b> can act on
            these requests.
          </div>
        )}

        {isLoading ? (
          <Loader />
        ) : !approvals.length ? (
          <div className="vm-empty">No requests pending approval</div>
        ) : (
          <div className="vm-tblwrap">
            <table className="vm-table">
              <thead>
                <tr>
                  <th>Code</th>
                  <th>Name</th>
                  <th>Type</th>
                  <th>Request</th>
                  <th>Submitted</th>
                  <th>Action</th>
                </tr>
              </thead>
              <tbody>
                {approvals.map((v) => {
                  const isMod = v.pending && Object.keys(v.pending).length > 0;
                  const eff = getEffectiveVendor(v);
                  return (
                    <tr key={v.code}>
                      <td>{v.code}</td>
                      <td>{eff.name}</td>
                      <td>{v.vtype}</td>
                      <td>{isMod ? "Modify" : "Create"}</td>
                      <td>{v.updated}</td>
                      <td>
                        <button
                          type="button"
                          className="vm-btn vm-btn--primary vm-btn--sm"
                          onClick={() => setReviewVendor(v)}
                        >
                          Review
                        </button>
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
        )}
      </div>

      {reviewVendor && (
        <VendorReviewModal
          vendor={reviewVendor}
          isApprover={ctx.isApprover}
          canUnmask={ctx.canUnmask}
          onClose={() => setReviewVendor(null)}
          onApprove={handleApprove}
          onReject={handleReject}
          busy={approving || rejecting}
        />
      )}

      {toast && (
        <Toast
          error={toast.isError}
          label={toast.label}
          onClose={() => setToast(null)}
        />
      )}
    </>
  );
}

export default function VendorApprovals({ parentRoute = "/works-ui/employee/works" }) {
  const { t } = useTranslation();
  const tenantId = Digit.ULBService.getCurrentTenantId();
  const ctx = Digit.Hooks.works.useVendorMasterContext();
  const { data: approvals = [] } = Digit.Hooks.works.useVendorApprovals(tenantId);

  return (
    <div className="cap-page">
      <VendorMasterTopBar
        parentRoute={parentRoute}
        activeTab="approvals"
        breadcrumbCurrent={t("WORKS_VM_APPROVALS_TITLE", "Vendor Approvals")}
        backTo={`${parentRoute}/inbox`}
        ctx={ctx}
        pendingCount={approvals.length}
      />
      <VendorApprovalsPanel />
    </div>
  );
}
