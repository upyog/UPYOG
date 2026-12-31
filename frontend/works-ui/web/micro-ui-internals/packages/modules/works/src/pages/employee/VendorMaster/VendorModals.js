import React, { useState } from "react";

export const statusPillClass = (status) =>
  status === "Blacklisted/Debarred" ? "vm-pill--Blacklisted" : `vm-pill--${status}`;

export const approvalPillClass = (approval) =>
  approval === "Pending Approval" ? "vm-pill--Pending" : `vm-pill--${approval}`;

export function VendorDetailGrid({ vendor, canUnmask }) {
  if (!vendor) return null;
  const {
    maskVendorField,
    formatVendorAddress,
    isCorpEntity,
    VENDOR_REG_RULES,
  } = Digit.Hooks.works;

  const mask = (k) => maskVendorField(k, vendor[k], canUnmask);
  const regRule = vendor.etype && vendor.etype !== "Individual" ? VENDOR_REG_RULES[vendor.etype] : null;

  const Item = ({ label, value, extra }) => (
    <div className="vm-dl__item">
      <span>{label}</span>
      <b>{value || "—"}</b>
      {extra}
    </div>
  );

  return (
    <div className="vm-dl">
      <Item label="Vendor Type" value={vendor.vtype} />
      <Item label="Code" value={vendor.code} />
      <Item
        label="Name"
        value={vendor.name}
        extra={
          vendor.prevName ? (
            <div className="vm-prev-note">Previous name: {vendor.prevName}</div>
          ) : null
        }
      />
      <Item label="Type" value={vendor.etype} />
      {regRule && <Item label={regRule.label} value={vendor.reg} />}
      <Item label="Status" value={vendor.status} />
      <Item label="Correspondence Address" value={formatVendorAddress(vendor, "corr")} />
      <Item label="Permanent Address" value={formatVendorAddress(vendor, "perm")} />
      <Item label="Contact Person" value={vendor.contact} />
      <Item label="Mobile Number" value={vendor.mobile} />
      <Item label="Email ID" value={vendor.email} />
      <Item label="Fax Number" value={vendor.fax} />
      {isCorpEntity(vendor.etype) && <Item label="Company Website URL" value={vendor.url} />}
      <Item label="Narration" value={vendor.narr} />
      <Item label="GST/TIN No" value={mask("gstin")} />
      <Item label="GST Registered State/UT" value={vendor.gstState} />
      <Item label="PAN No" value={mask("pan")} />
      <Item label="EPF No" value={vendor.epf} />
      <Item label="ESI No" value={vendor.esi} />
      <Item label="Bank Name" value={mask("bankName")} />
      <Item label="IFSC Code" value={mask("ifsc")} />
      <Item label="Bank Account Number" value={mask("acc")} />
      {vendor.status === "Blacklisted/Debarred" && (
        <>
          <Item label="Blacklist Reason" value={vendor.blReason} />
          <Item label="Order Reference" value={vendor.blOrder} />
        </>
      )}
    </div>
  );
}

export function VendorHistoryTimeline({ history = [] }) {
  if (!history.length) {
    return <div className="vm-empty">No history recorded yet.</div>;
  }
  return (
    <div className="vm-tl">
      {[...history].reverse().map((h, idx) => (
        <div className="vm-tl__item" key={`${h.t}-${idx}`}>
          <b>{h.a}</b>{" "}
          <span className="vm-tl__meta">
            · {h.u} · {h.t}
          </span>
          {h.r ? (
            <div className="vm-tl__meta" style={{ marginTop: 2 }}>
              Remark: {h.r}
            </div>
          ) : null}
        </div>
      ))}
    </div>
  );
}

export function VendorHistoryModal({ vendor, onClose }) {
  if (!vendor) return null;
  return (
    <div className="vm-modal-bg" onClick={(e) => e.target === e.currentTarget && onClose()}>
      <div className="vm-modal" role="dialog" aria-modal="true">
        <h3 className="vm-modal__title">History – {vendor.code}</h3>
        <VendorHistoryTimeline history={vendor.history} />
        <div className="vm-actions vm-actions--end" style={{ marginTop: 16 }}>
          <button type="button" className="vm-btn vm-btn--primary" onClick={onClose}>
            Close
          </button>
        </div>
      </div>
    </div>
  );
}

export function ChangeStatusModal({ vendor, onClose, onSave, busy = false }) {
  const [status, setStatus] = useState(vendor?.status || "Active");
  const [blReason, setBlReason] = useState(vendor?.blReason || "");
  const [blOrder, setBlOrder] = useState(vendor?.blOrder || "");
  const [remark, setRemark] = useState("");
  const [err, setErr] = useState("");

  if (!vendor) return null;
  const isBL = status === "Blacklisted/Debarred";

  const handleSave = async () => {
    if (isBL && (!blReason.trim() || !blOrder.trim())) {
      setErr("VC07 · Reason and order reference are required for Blacklisted/Debarred");
      return;
    }
    setErr("");
    try {
      await onSave({
        code: vendor.code,
        status,
        blReason: isBL ? blReason : "",
        blOrder: isBL ? blOrder : "",
        remark,
      });
    } catch (e) {
      setErr(e?.message || "Failed to update status");
    }
  };

  return (
    <div className="vm-modal-bg" onClick={(e) => e.target === e.currentTarget && onClose()}>
      <div className="vm-modal" role="dialog" aria-modal="true" style={{ maxWidth: 560 }}>
        <h3 className="vm-modal__title">Change Status – {vendor.code}</h3>

        <div className="vm-fld" style={{ marginBottom: 12 }}>
          <label htmlFor="vm-ns-stat">
            New Status <span className="vm-req">*</span>
          </label>
          <select
            id="vm-ns-stat"
            className="vm-select"
            value={status}
            onChange={(e) => setStatus(e.target.value)}
          >
            <option value="Active">Active</option>
            <option value="Inactive">Inactive</option>
            <option value="Blacklisted/Debarred">Blacklisted/Debarred</option>
          </select>
        </div>

        {isBL && (
          <>
            <div className="vm-fld" style={{ marginBottom: 12 }}>
              <label htmlFor="vm-ns-reason">
                Blacklist Reason <span className="vm-req">*</span>
              </label>
              <input
                id="vm-ns-reason"
                type="text"
                className="vm-input"
                maxLength={250}
                value={blReason}
                onChange={(e) => setBlReason(e.target.value)}
              />
            </div>
            <div className="vm-fld" style={{ marginBottom: 12 }}>
              <label htmlFor="vm-ns-order">
                Order Reference <span className="vm-req">*</span>
              </label>
              <input
                id="vm-ns-order"
                type="text"
                className="vm-input"
                maxLength={100}
                value={blOrder}
                onChange={(e) => setBlOrder(e.target.value)}
              />
            </div>
          </>
        )}

        <div className="vm-fld" style={{ marginBottom: 8 }}>
          <label htmlFor="vm-ns-rem">Remark</label>
          <input
            id="vm-ns-rem"
            type="text"
            className="vm-input"
            value={remark}
            onChange={(e) => setRemark(e.target.value)}
          />
        </div>

        {err && <div className="vm-err-text">{err}</div>}
        <div className="vm-hint">
          Inactive / Blacklisted vendors disappear from other modules&apos; lookups but stay visible in View/Modify.
        </div>

        <div className="vm-actions vm-actions--end" style={{ marginTop: 18 }}>
          <button type="button" className="vm-btn" onClick={onClose} disabled={busy}>
            Cancel
          </button>
          <button type="button" className="vm-btn vm-btn--primary" onClick={handleSave} disabled={busy}>
            {busy ? "Updating..." : "Update Status"}
          </button>
        </div>
      </div>
    </div>
  );
}

export function VendorReviewModal({
  vendor,
  isApprover,
  canUnmask,
  onClose,
  onApprove,
  onReject,
  busy = false,
}) {
  const [remark, setRemark] = useState("");
  const [err, setErr] = useState("");

  if (!vendor) return null;

  const {
    maskVendorField,
    VENDOR_FIELD_LABELS,
    VENDOR_SENSITIVE_FIELDS,
  } = Digit.Hooks.works;

  const pendingKeys = Object.keys(vendor.pending || {}).filter((k) => k !== "prevName");
  const isModify = pendingKeys.length > 0;

  const handleReject = async () => {
    if (!remark.trim()) {
      setErr("A remark is mandatory on rejection");
      return;
    }
    setErr("");
    await onReject({ code: vendor.code, remark: remark.trim() });
  };

  const handleApprove = async () => {
    setErr("");
    await onApprove({ code: vendor.code, remark: remark.trim() });
  };

  return (
    <div className="vm-modal-bg" onClick={(e) => e.target === e.currentTarget && onClose()}>
      <div className="vm-modal" role="dialog" aria-modal="true">
        <h3 className="vm-modal__title">
          Review {isModify ? "Modify" : "Create"} Request – {vendor.code}
        </h3>

        {isModify ? (
          <>
            <h4 className="moe-sub-header" style={{ marginTop: 0 }}>
              Changes Requested
            </h4>
            <div className="vm-tblwrap" style={{ marginBottom: 14 }}>
              <table className="vm-table vm-table--diff">
                <thead>
                  <tr>
                    <th>Field</th>
                    <th>Approved Value</th>
                    <th>Requested Value</th>
                  </tr>
                </thead>
                <tbody>
                  {pendingKeys.map((k) => (
                    <tr key={k}>
                      <td>
                        {VENDOR_FIELD_LABELS[k] || k}
                        {VENDOR_SENSITIVE_FIELDS.includes(k) && (
                          <span className="vm-tag">Sensitive</span>
                        )}
                      </td>
                      <td className="vm-diff-old">
                        {maskVendorField(k, vendor[k], canUnmask)}
                      </td>
                      <td className="vm-diff-new">
                        {maskVendorField(k, vendor.pending[k], canUnmask)}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </>
        ) : (
          <VendorDetailGrid vendor={vendor} canUnmask={canUnmask} />
        )}

        <h4 className="moe-sub-header">History</h4>
        <VendorHistoryTimeline history={vendor.history} />

        {isApprover ? (
          <>
            <div className="vm-fld" style={{ marginTop: 14 }}>
              <label htmlFor="vm-ap-rem">
                Remark <span className="vm-req">(mandatory on rejection)</span>
              </label>
              <textarea
                id="vm-ap-rem"
                className="vm-textarea"
                rows={2}
                value={remark}
                onChange={(e) => {
                  setRemark(e.target.value);
                  if (err) setErr("");
                }}
              />
              {err && <div className="vm-err-text">{err}</div>}
            </div>
            <div className="vm-actions vm-actions--end" style={{ marginTop: 16 }}>
              <button type="button" className="vm-btn" onClick={onClose} disabled={busy}>
                Close
              </button>
              <button type="button" className="vm-btn vm-btn--danger" onClick={handleReject} disabled={busy}>
                Reject
              </button>
              <button type="button" className="vm-btn vm-btn--primary" onClick={handleApprove} disabled={busy}>
                Approve
              </button>
            </div>
          </>
        ) : (
          <>
            <div className="moe-banner moe-banner--warn" style={{ marginTop: 14 }}>
              Only a Verifier / Approver can act on this request.
            </div>
            <div className="vm-actions vm-actions--end" style={{ marginTop: 14 }}>
              <button type="button" className="vm-btn vm-btn--primary" onClick={onClose}>
                Close
              </button>
            </div>
          </>
        )}
      </div>
    </div>
  );
}
