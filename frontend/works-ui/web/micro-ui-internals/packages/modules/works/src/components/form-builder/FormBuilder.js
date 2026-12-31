import React, { createContext, useCallback, useContext, useEffect, useImperativeHandle, useMemo, useRef, useState } from "react";
import "./formBuilder.css";
import * as E from "./formEngine";
import { loadPersistedForm, savePersistedForm, clearPersistedForm } from "./formStorage";
import { useOptions } from "./useOption";
import TableRepeat from "./TableRepeat";
import {
    MultiSelectControl,
    SearchableSelectControl,
    CheckboxGroupControl,
    ToggleControl,
    DecimalControl,
    PhoneControl,
    EmailControl,
    LocationControl,
    DisplayBlock,
} from "./ExtraControls";
import DocumentPreviewModal from "./DocumentPreviewModal";

const Ctx = createContext(null);
const useCtx = () => useContext(Ctx);
const pendingClearTimers = new Map();

const formatFileSize = (bytes) => {
    if (!bytes && bytes !== 0) return "";
    if (bytes < 1024) return `${bytes} B`;
    if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`;
    return `${(bytes / (1024 * 1024)).toFixed(2)} MB`;
};

/* ───────── accordion panel (used for sections AND repeat items) ───────── */
function Panel({ id, title, open, onToggle, errorCount = 0, order, action, footer, children }) {
    const { tr } = useCtx();
    return (
        <section
            id={id}
            className={`fb-panel ${order ? "fb-panel--section" : "fb-panel--item"} ${open ? "is-open" : ""} ${errorCount ? "has-error" : ""}`}
        >
            <div className="fb-panel__bar">
                <button type="button" className="fb-panel__trigger" aria-expanded={open} onClick={onToggle}>
                    {order && <span className="fb-order" aria-hidden="true">{order}</span>}
                    <span className="fb-panel__title">{title}</span>
                    {errorCount > 0 && (
                        <span className="fb-badge" aria-label={tr("FB_ERRORS_COUNT", { count: errorCount })}>
                            {tr(errorCount === 1 ? "FB_ERROR_ONE" : "FB_ERROR_MANY", { count: errorCount })}
                        </span>
                    )}
                    <span className={`fb-chevron ${open ? "is-open" : ""}`} aria-hidden="true" />
                </button>
                {action && <div className="fb-panel__actions">{action}</div>}
            </div>
            {/* hidden, not unmounted, so collapsing never loses data */}
            <div className="fb-panel__body" hidden={!open}>
                {children}
                {footer && <div className="fb-panel__footer">{footer}</div>}
            </div>
        </section>
    );
}

/* ───────── layout ───────── */
function FieldGrid({ fields, scope, columns = 2 }) {
    const { values } = useCtx();
    return (
        <div className="fb-grid" style={{ "--fb-cols": columns }}>
            {fields.map((f) => E.isVisible(f, values, scope) && <Field key={f.name} field={f} siblings={fields} scope={scope} />)}
        </div>
    );
}

/* ───────── repeat: Add / Remove, nestable ───────── */
function Repeat({ field, scope }) {
    const c = useCtx();
    if (field.layout === "table") {
        return <TableRepeat field={field} scope={scope} ctx={c} />;
    }
    const path = E.join(scope, field.name);
    const items = E.getIn(c.values, path) || [];
    const canAdd = !c.readOnly && (!field.max || items.length < field.max);
    const canRemove = !c.readOnly && items.length > (field.min || 0);
    const error = c.errors[path];
    const itemLabel = c.tr(field.itemLabel || "FB_ITEM");
    const addText = field.addLabel ? c.tr(field.addLabel) : c.tr("FB_ADD", { item: itemLabel });
    const isNested = Boolean(scope);

    return (
        <div className={`fb-repeat ${isNested ? "fb-repeat--nested" : "fb-repeat--root"}`}>
            <div className="fb-repeat__header">
                <div className="fb-repeat__meta">
                    <span className="fb-repeat__title">{itemLabel}s</span>
                    <span className="fb-repeat__count">{items.length}{field.max ? ` / ${field.max}` : ""}</span>
                </div>
                {canAdd && (
                    <button type="button" className="fb-btn fb-btn--secondary fb-btn--sm" onClick={() => c.addItem(path, field)}>
                        <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2.5" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
                            <line x1="12" y1="5" x2="12" y2="19" />
                            <line x1="5" y1="12" x2="19" y2="12" />
                        </svg>
                        <span>{addText}</span>
                    </button>
                )}
            </div>

            {items.map((item, i) => {
                const itemPath = `${path}.${i}`;
                return (
                    <Panel
                        key={i}
                        title={E.itemTitle(field, c.values, itemPath, i, c.tr)}
                        open={!c.collapsed.has(itemPath)}
                        onToggle={() => c.toggleItem(itemPath)}
                        errorCount={c.countErrors(itemPath)}
                        action={
                            canRemove && (
                                <button
                                    type="button"
                                    className="fb-link-danger"
                                    onClick={() => c.removeItem(path, i, field, item)}
                                    title={c.tr("FB_REMOVE")}
                                >
                                    <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
                                        <polyline points="3 6 5 6 21 6" />
                                        <path d="M19 6l-1 14a2 2 0 0 1-2 2H8a2 2 0 0 1-2-2L5 6" />
                                        <path d="M10 11v6" />
                                        <path d="M14 11v6" />
                                    </svg>
                                    <span>{c.tr("FB_REMOVE")}</span>
                                </button>
                            )
                        }
                    >
                        <FieldGrid fields={field.fields} scope={itemPath} columns={field.columns} />
                    </Panel>
                );
            })}

            {error && <p className="fb-error" role="alert" data-error="true" tabIndex={-1}>{error}</p>}

            {canAdd && items.length > 0 && (
                <button type="button" className="fb-btn fb-btn--dashed" onClick={() => c.addItem(path, field)}>
                    <svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2.4" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
                        <line x1="12" y1="5" x2="12" y2="19" />
                        <line x1="5" y1="12" x2="19" y2="12" />
                    </svg>
                    <span>{addText}</span>
                </button>
            )}
        </div>
    );
}

/* ───────── one field = label + control + error/warning ───────── */
const NO_FOR = ["radio", "checkboxGroup", "dateRange", "fileList", "computed", "summaryTable", "location", "latLng"];
const DISPLAY_BLOCK_TYPES = ["sectionHeader", "divider", "infoBanner", "keyValue"];

function Field({ field, siblings, scope }) {
    const c = useCtx();
    if (field.type === "repeat") return <Repeat field={field} scope={scope} />;
    if (DISPLAY_BLOCK_TYPES.includes(field.type)) return <DisplayBlock field={field} scope={scope} ctx={c} />;

    const path = E.join(scope, field.name);
    const id = `fb-${path.replace(/\./g, "-")}`;
    const error = c.errors[path];
    const warning = c.warnings[path];
    const required = E.isRequired(field, c.values, scope);
    const label = field.label ? c.tr(field.label) : "";

    const applyTransform = (val) => {
        if (typeof val !== "string" || !["text", "textarea"].includes(field.type)) return val;
        if (field.transform === "uppercase") return val.toUpperCase();
        if (field.transform === "lowercase") return val.toLowerCase();
        if (field.transform === "trim") return val.trim();
        if (field.transform === "digits") return val.replace(/\D/g, "");
        if (field.transform === "fax") return val.replace(/[^\d+\-\s]/g, "");
        return val;
    };

    // Changing a field clears every dropdown that depends on it (State → District → Ward)
    const onChange = (v) =>
        c.setMany([[path, applyTransform(v)], ...[...E.dependents(siblings, field.name)].map((n) => [E.join(scope, n), ""])]);

    const isFieldExternallyDisabled =
        c.disabledFields instanceof Set
            ? c.disabledFields.has(path)
            : Array.isArray(c.disabledFields)
            ? c.disabledFields.includes(path)
            : Boolean(c.disabledFields?.[path]);
    const disabled =
        c.readOnly ||
        !!field.readOnly ||
        isFieldExternallyDisabled ||
        (field.disabledWhen ? E.check(field.disabledWhen, c.values, scope) : false);
    const badge = c.fieldBadges?.[path];

    const fieldClasses = [
        "fb-field",
        `fb-field--type-${field.type}`,
        field.span ? "fb-field--span" : "",
        error ? "has-error" : "",
    ]
        .filter(Boolean)
        .join(" ");

    return (
        <div
            className={fieldClasses}
            data-error={error ? "true" : undefined}
            style={field.span ? { "--fb-span": field.span } : undefined}
        >
            {field.type !== "checkbox" && label &&
                (NO_FOR.includes(field.type) ? (
                    <span className="fb-label">
                        {label}
                        {required && <span className="fb-req"> *</span>}
                        {badge && <span className={`fb-field-badge fb-field-badge--${badge.tone || "info"}`}>{badge.label}</span>}
                    </span>
                ) : (
                    <label className="fb-label" htmlFor={id}>
                        {label}
                        {required && <span className="fb-req"> *</span>}
                        {badge && <span className={`fb-field-badge fb-field-badge--${badge.tone || "info"}`}>{badge.label}</span>}
                    </label>
                ))}
            <Control
                field={field} label={label} id={id} path={path} scope={scope}
                value={E.getIn(c.values, path)} onChange={onChange}
                onBlur={() => c.validateField?.(field, scope)}
                disabled={disabled} invalid={!!error}
                required={required}
            />
            {error && <p className="fb-error" role="alert">{error}</p>}
            {!error && warning && <p className="fb-warning">{warning}</p>}
            {!error && !warning && field.helpText && <p className="fb-hint">{c.tr(field.helpText)}</p>}
        </div>
    );
}

/* ───────── controls ───────── */
const toFile = (f) => ({ name: f.name, size: f.size, type: f.type, uploadedOn: E.todayInIndia(), file: f });

const uploadToFilestore = async (rawFile, field, { uploadModule, onUploadFile } = {}) => {
    if (field?.maxSizeMB && rawFile.size > field.maxSizeMB * 1024 * 1024) {
        throw new Error(`File "${rawFile.name}" exceeds the ${field.maxSizeMB} MB limit.`);
    }
    if (typeof onUploadFile === "function") {
        const customRes = await onUploadFile(rawFile, field);
        if (customRes?.fileStoreId) return { ...toFile(rawFile), ...customRes };
        throw new Error(`Failed to upload "${rawFile.name}". Please try again.`);
    }
    const tenantId =
        window?.Digit?.ULBService?.getCurrentTenantId?.() ||
        window?.Digit?.ULBService?.getStateId?.() ||
        "pg";
    const mod = field?.uploadModule || uploadModule || "WORKS";
    const res = await window.Digit.UploadServices.Filestorage(mod, rawFile, tenantId);
    const fileStoreId = res?.data?.files?.[0]?.fileStoreId;
    if (!fileStoreId) {
        throw new Error(`Failed to upload "${rawFile.name}". Please try again.`);
    }
    return { ...toFile(rawFile), fileStoreId };
};

function FileControl({ field, base, value, onChange, disabled, types, tr }) {
    const { uploadModule, onUploadFile, onPreviewFile } = useCtx();
    const [uploading, setUploading] = useState(false);
    const [uploadError, setUploadError] = useState(null);

    const handleFileChange = async (e) => {
        const f = e.target.files?.[0];
        e.target.value = "";
        if (!f) return;
        setUploadError(null);
        setUploading(true);
        try {
            const uploaded = await uploadToFilestore(f, field, { uploadModule, onUploadFile });
            onChange(uploaded);
        } catch (err) {
            setUploadError(E.extractApiError(err, "File upload failed. Please try again."));
        } finally {
            setUploading(false);
        }
    };

    if (value) {
        return (
            <div style={{ display: "flex", flexDirection: "column", gap: "8px" }}>
                <div className="fb-file-chip">
                    <div className="fb-file-chip__info">
                        <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
                            <path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z" />
                            <polyline points="14 2 14 8 20 8" />
                        </svg>
                        <span className="fb-file-chip__name">{value.name}</span>
                        {value.size ? <span className="fb-file-chip__size">({formatFileSize(value.size)})</span> : null}
                    </div>
                    <div className="fb-file-chip__actions">
                        {(value.fileStoreId || value.file) && (
                            <button type="button" className="fb-link-action" onClick={() => onPreviewFile?.(value)}>
                                {tr("FB_PREVIEW")}
                            </button>
                        )}
                        {!disabled && (
                            <button type="button" className="fb-link-danger" onClick={() => onChange(undefined)}>
                                {tr("FB_REMOVE")}
                            </button>
                        )}
                    </div>
                </div>
                {field.requireDocName !== false && (
                    <>
                        <label style={{ fontSize: "12.5px", fontWeight: 600, color: "#334155" }}>
                            {tr(field.docNameLabel || "FB_DOC_NAME_LABEL")}
                            <span className="fb-req"> *</span>
                        </label>
                        <input
                            type="text"
                            className="fb-input"
                            disabled={disabled}
                            required
                            placeholder={tr(field.docNamePlaceholder || "FB_DOC_NAME_PLACEHOLDER")}
                            aria-label={tr(field.docNameLabel || "FB_DOC_NAME_LABEL")}
                            value={value.documentName ?? ""}
                            onChange={(e) => onChange({ ...value, documentName: e.target.value })}
                        />
                    </>
                )}
            </div>
        );
    }

    return (
        <div>
            <div className="fb-upload-box">
                <input
                    {...base}
                    disabled={disabled || uploading}
                    className="fb-upload-input"
                    type="file"
                    accept={acceptOf(field)}
                    onChange={handleFileChange}
                />
                <p className="fb-hint">
                    {uploading ? "Uploading file..." : tr("FB_FILE_HINT", { types, size: field.maxSizeMB })}
                </p>
            </div>
            {uploadError && <p className="fb-error" role="alert">{uploadError}</p>}
        </div>
    );
}

function FileListControl({ field, base, value, onChange, disabled, tr }) {
    const { uploadModule, onUploadFile, onPreviewFile } = useCtx();
    const list = value || [];
    const [uploading, setUploading] = useState(false);
    const [uploadError, setUploadError] = useState(null);

    const handleFilesChange = async (e) => {
        const files = Array.from(e.target.files || []);
        e.target.value = "";
        if (files.length === 0) return;

        if (field.maxFiles && list.length + files.length > field.maxFiles) {
            setUploadError(`You can upload a maximum of ${field.maxFiles} files.`);
            return;
        }

        setUploadError(null);
        setUploading(true);
        try {
            const uploadedFiles = await Promise.all(
                files.map((f) => uploadToFilestore(f, field, { uploadModule, onUploadFile }))
            );
            onChange([...list, ...uploadedFiles]);
        } catch (err) {
            setUploadError(E.extractApiError(err, "File upload failed. Please try again."));
        } finally {
            setUploading(false);
        }
    };

    return (
        <div className="fb-filelist">
            <div className="fb-upload-box">
                <input
                    {...base}
                    disabled={disabled || uploading}
                    className="fb-upload-input"
                    type="file"
                    multiple
                    accept={acceptOf(field)}
                    onChange={handleFilesChange}
                />
                <p className="fb-hint">
                    {uploading
                        ? "Uploading file(s)..."
                        : tr("FB_FILES_COUNT", { count: list.length, max: field.maxFiles, size: field.maxSizeMB })}
                </p>
            </div>
            {uploadError && <p className="fb-error" role="alert">{uploadError}</p>}
            {list.length > 0 && (
                <div className="fb-table-wrap">
                    <table className="fb-table">
                        <thead>
                            <tr>
                                <th>{tr("FB_COL_NAME")}</th>
                                {field.requireDocName !== false && (
                                    <th>
                                        {tr(field.docNameLabel || "FB_DOC_NAME_LABEL")}
                                        <span className="fb-req"> *</span>
                                    </th>
                                )}
                                <th>{tr("FB_COL_TYPE")}</th>
                                <th>{tr("FB_COL_UPLOADED")}</th>
                                <th className="fb-table__actions-col" />
                            </tr>
                        </thead>
                        <tbody>
                            {list.map((f, i) => (
                                <tr key={f.fileStoreId || i}>
                                    <td>
                                        <span className="fb-table__filename">{f.name}</span>
                                        {f.size ? <span className="fb-file-chip__size"> ({formatFileSize(f.size)})</span> : null}
                                    </td>
                                    {field.requireDocName !== false && (
                                        <td>
                                            <input
                                                type="text"
                                                className="fb-input"
                                                disabled={disabled}
                                                required
                                                placeholder={tr(field.docNamePlaceholder || "FB_DOC_NAME_PLACEHOLDER")}
                                                value={f.documentName ?? ""}
                                                onChange={(e) => {
                                                    const nextName = e.target.value;
                                                    onChange(
                                                        list.map((item, idx) =>
                                                            idx === i ? { ...item, documentName: nextName } : item
                                                        )
                                                    );
                                                }}
                                            />
                                        </td>
                                    )}
                                    <td><span className="fb-type-badge">{(f.type || "PDF").split("/").pop().toUpperCase()}</span></td>
                                    <td>{f.uploadedOn}</td>
                                    <td className="fb-table__actions-col">
                                        {(f.fileStoreId || f.file) && (
                                            <button type="button" className="fb-link-action" onClick={() => onPreviewFile?.(f)}>
                                                {tr("FB_PREVIEW")}
                                            </button>
                                        )}
                                        {!disabled && (
                                            <button type="button" className="fb-link-danger" onClick={() => onChange(list.filter((_, k) => k !== i))}>
                                                {tr("FB_REMOVE")}
                                            </button>
                                        )}
                                    </td>
                                </tr>
                            ))}
                        </tbody>
                    </table>
                </div>
            )}
        </div>
    );
}
const acceptOf = (f) => (f.fileTypes || []).map((t) => `.${t}`).join(",");

function Choice({ field, id, value, onChange, onBlur, disabled, scope }) {
    const { values, loadOptions, tr, setMany } = useCtx();
    const { options, loading, waiting } = useOptions(field, values, scope, loadOptions);
    const isStatic = Array.isArray(field.options);
    const prefix = field.options?.labelPrefix;

    const handlePick = (nextVal) => {
        onChange(nextVal);
        if (field.copyMap && typeof field.copyMap === "object") {
            const opt = options.find((o) => o.value === nextVal);
            if (opt) {
                const pairs = Object.entries(field.copyMap)
                    .filter(([, srcProp]) => opt[srcProp] !== undefined)
                    .map(([targetField, srcProp]) => [E.join(scope, targetField), opt[srcProp]]);
                if (pairs.length) setMany(pairs);
            }
        }
    };

    // Static options: label is a key. Master options: translate <labelPrefix>_<code> if it exists, else use the master's name.
    const text = (o) => {
        if (isStatic) return tr(o.label);
        if (prefix) {
            const k = `${prefix}_${o.value}`;
            const r = tr(k);
            if (r !== k) return r;
        }
        return o.label;
    };

    if (field.type === "radio")
        return (
            <div className="fb-radios" role="radiogroup">
                {options.map((o) => {
                    const checked = value === o.value;
                    const optDisabled =
                        disabled ||
                        Boolean(o.disabled) ||
                        (Array.isArray(field.enabledValues) && !field.enabledValues.includes(o.value));
                    return (
                        <label key={o.value} className={`fb-radio-pill ${checked ? "is-checked" : ""} ${optDisabled ? "is-disabled" : ""}`}>
                            <input
                                type="radio"
                                name={id}
                                disabled={optDisabled}
                                checked={checked}
                                onChange={() => !optDisabled && handlePick(o.value)}
                                onBlur={onBlur}
                            />
                            <span className="fb-radio-pill__dot" aria-hidden="true" />
                            <span className="fb-radio-pill__text">{text(o)}</span>
                        </label>
                    );
                })}
            </div>
        );
    return (
        <div className="fb-select-wrap">
            <select id={id} className="fb-input fb-select" value={value ?? ""} disabled={disabled || waiting} onChange={(e) => handlePick(e.target.value)} onBlur={onBlur}>
                <option value="">{loading ? tr("FB_LOADING") : waiting ? tr("FB_SELECT_PARENT") : tr("FB_SELECT")}</option>
                {options.map((o) => (
                    <option key={o.value} value={o.value} disabled={Boolean(o.disabled)}>{text(o)}</option>
                ))}
            </select>
        </div>
    );
}

function AmountControl({ field, base, value, onChange, scope }) {
    const { values, tr } = useCtx();
    const [blockedMsg, setBlockedMsg] = useState("");

    const capRule = field.maxFieldWhen;
    const isCapActive = capRule ? E.check(capRule, values, scope) : false;
    const rawCap = isCapActive ? E.lookup(values, scope, capRule.maxField) : null;
    const maxVal = rawCap != null && rawCap !== "" ? parseFloat(rawCap) : NaN;
    const hasCap = isCapActive && !Number.isNaN(maxVal) && maxVal > 0;
    const formattedCap = hasCap
        ? `₹${maxVal.toLocaleString("en-IN", { maximumFractionDigits: 2 })}`
        : "";

    useEffect(() => {
        if (!hasCap) {
            setBlockedMsg("");
            return;
        }
        const cur = parseFloat(value);
        if (!Number.isNaN(cur) && cur > maxVal) {
            setBlockedMsg(tr(capRule.disclaimer, { amount: formattedCap }));
        }
    }, [hasCap, value, maxVal, capRule, formattedCap, tr]);

    const handleChange = (e) => {
        const next = e.target.value;
        if (!/^\d*(\.\d{0,2})?$/.test(next)) return;
        if (hasCap && next !== "") {
            const num = parseFloat(next);
            if (!Number.isNaN(num) && num > maxVal) {
                setBlockedMsg(tr(capRule.disclaimer, { amount: formattedCap }));
                return;
            }
        }
        setBlockedMsg("");
        onChange(next);
    };

    return (
        <div>
            <div className="fb-amount-wrap">
                <span className="fb-amount-prefix" aria-hidden="true">₹</span>
                <input
                    {...base}
                    className="fb-input fb-input--amount"
                    type="text"
                    inputMode="decimal"
                    placeholder="0.00"
                    value={value ?? ""}
                    onChange={handleChange}
                />
            </div>
            {blockedMsg && (
                <p className="fb-warning" role="alert" style={{ marginTop: 6 }}>
                    {blockedMsg}
                </p>
            )}
        </div>
    );
}

function Control(p) {
    const ctx = useCtx();
    const { tr, values, customFields = {} } = ctx;
    const { field, id, value, onChange, onBlur, disabled, invalid } = p;
    const base = { id, disabled, className: "fb-input", "aria-invalid": invalid || undefined, onBlur };
    const types = (field.fileTypes || []).join(", ").toUpperCase();

    const Custom = customFields[field.type];
    if (Custom) return <Custom {...p} ctx={ctx} />;

    switch (field.type) {
        case "text":
            return <input {...base} type="text" maxLength={field.maxLength} placeholder={field.placeholder ? tr(field.placeholder) : undefined} value={value ?? ""} onChange={(e) => onChange(e.target.value)} />;
        case "textarea": {
            const strVal = value ?? "";
            return (
                <div>
                    <textarea
                        {...base}
                        rows={field.rows || 3}
                        maxLength={field.maxLength}
                        placeholder={field.placeholder ? tr(field.placeholder) : undefined}
                        value={strVal}
                        onChange={(e) => onChange(e.target.value)}
                    />
                    {(field.minLength || field.maxLength) && (
                        <p className="fb-hint">
                            {strVal.length}
                            {field.maxLength ? ` / ${field.maxLength}` : ""} {tr("FB_CHARS")}
                            {field.minLength ? ` (min ${field.minLength})` : ""}
                        </p>
                    )}
                </div>
            );
        }
        case "integer":
            return <input {...base} type="text" inputMode="numeric" value={value ?? ""} onChange={(e) => /^\d*$/.test(e.target.value) && onChange(e.target.value)} />;
        case "decimal":
        case "percentage":
            return <DecimalControl {...p} base={base} />;
        case "amount":
            return <AmountControl {...p} base={base} />;
        case "phone":
            return <PhoneControl {...p} base={base} />;
        case "email":
            return <EmailControl {...p} base={base} tr={tr} />;
        case "select":
        case "radio":
            return <Choice {...p} />;
        case "multiselect":
            return <MultiSelectControl {...p} ctx={ctx} />;
        case "searchableSelect":
        case "autocomplete":
            return <SearchableSelectControl {...p} ctx={ctx} />;
        case "checkboxGroup":
            return <CheckboxGroupControl {...p} ctx={ctx} />;
        case "toggle":
        case "switch":
            return <ToggleControl {...p} tr={tr} />;
        case "time":
            return <input {...base} type="time" value={value ?? ""} onChange={(e) => onChange(e.target.value)} />;
        case "datetime":
            return <input {...base} type="datetime-local" value={value ?? ""} onChange={(e) => onChange(e.target.value)} />;
        case "location":
        case "latLng":
            return <LocationControl {...p} tr={tr} />;
        case "checkbox":
            return (
                <label className={`fb-checkbox-card ${value ? "is-checked" : ""} ${disabled ? "is-disabled" : ""}`} htmlFor={id}>
                    <input id={id} type="checkbox" disabled={disabled} checked={!!value} onChange={(e) => onChange(e.target.checked)} />
                    <span className="fb-checkbox-card__text">
                        {tr(field.label)}
                        {(field.mustBeTrue || p.required) && <span className="fb-req"> *</span>}
                    </span>
                </label>
            );
        case "date": {
            const { min, max } = E.resolveDateBounds(field, values);
            return <input {...base} type="date" min={min} max={max} value={value ?? ""} onChange={(e) => onChange(e.target.value)} />;
        }
        case "dateRange":
            return (
                <div className="fb-date-range">
                    <div className="fb-date-range__item">
                        <span className="fb-date-range__sublabel">{tr("FB_FROM")}</span>
                        <input className="fb-input" type="date" aria-label={tr("FB_FROM")} disabled={disabled} value={value?.from ?? ""} onChange={(e) => onChange({ ...value, from: e.target.value })} />
                    </div>
                    <span className="fb-date-range__sep" aria-hidden="true">→</span>
                    <div className="fb-date-range__item">
                        <span className="fb-date-range__sublabel">{tr("FB_TO")}</span>
                        <input className="fb-input" type="date" aria-label={tr("FB_TO")} disabled={disabled} min={value?.from} value={value?.to ?? ""} onChange={(e) => onChange({ ...value, to: e.target.value })} />
                    </div>
                </div>
            );
        case "file":
            return <FileControl field={field} base={base} value={value} onChange={onChange} disabled={disabled} types={types} tr={tr} />;
        case "fileList":
            return <FileListControl field={field} base={base} value={value} onChange={onChange} disabled={disabled} tr={tr} />;
        case "computed":
            return <Computed field={field} />;
        case "summaryTable":
            return <SummaryTable field={field} />;
        default:
            return <p className="fb-error">{tr("FB_UNKNOWN_TYPE", { type: field.type })}</p>;
    }
}

function Computed({ field }) {
    const { computed } = useCtx();
    const p = computed[field.name] ?? 0;
    const isWarn = field.warnIfNotZero && p !== 0;
    return (
        <div className={`fb-computed-card ${isWarn ? "is-warn" : ""}`}>
            <div className={`fb-computed ${isWarn ? "is-warn" : ""}`}>
                {field.format === "currency" ? E.formatINR(p) : p}
            </div>
        </div>
    );
}

function SummaryTable({ field }) {
    const { clean, tr } = useCtx();
    const filterKeys = Array.isArray(field.filterKeys)
        ? field.filterKeys
        : (field.columns || []).map((c) => c.field).filter(Boolean);
    const rows = E.collect(clean, field.rows).filter(
        (r) => r && (filterKeys.length === 0 || filterKeys.some((k) => r[k] != null && r[k] !== ""))
    );
    const cell = (col, row) => {
        if (col.percentOf) {
            const base = E.toPaise(clean[col.percentOf]) || 0;
            return base ? `${(((E.toPaise(row[col.field]) || 0) / base) * 100).toFixed(2)}%` : "–";
        }
        return col.format === "currency" ? E.formatINR(E.toPaise(row[col.field]) || 0) : row[col.field] || "—";
    };
    return (
        <div className="fb-table-wrap">
            <table className="fb-table">
                <thead>
                    <tr>
                        {field.columns.map((c) => (
                            <th key={c.label} className={c.format === "currency" || c.percentOf ? "is-num" : ""}>
                                {tr(c.label)}
                            </th>
                        ))}
                    </tr>
                </thead>
                <tbody>
                    {rows.length > 0 ? (
                        rows.map((r, i) => (
                            <tr key={i}>
                                {field.columns.map((c) => (
                                    <td key={c.label} className={c.format === "currency" || c.percentOf ? "is-num" : ""}>
                                        {cell(c, r)}
                                    </td>
                                ))}
                            </tr>
                        ))
                    ) : (
                        <tr>
                            <td colSpan={field.columns.length} className="fb-table__empty">
                                {tr(field.emptyMessage || "FB_SUMMARY_EMPTY")}
                            </td>
                        </tr>
                    )}
                </tbody>
            </table>
        </div>
    );
}

/* ───────── the builder ───────── */
export default function FormBuilder({
    config,
    initialValues,
    loadOptions,
    validate,
    onSubmit,
    onSaveDraft,
    onCancel,
    onDirtyChange,
    onValuesChange,
    customFields = {},
    validators = {},
    initialOpenSections = "first",
    layout = "accordion",
    validateOnBlur = false,
    showHeader = true,
    showStepper = true,
    apiRef,
    tableRules = {},
    uploadModule,
    onUploadFile,
    persistKey,
    persistTtl = 86400,
    readOnly = false,
    disabledFields = null,
    fieldBadges = {},
    footerExtraActions = null,
    t = (k) => k, // your translate function, e.g. from useTranslation()
    messages = {}, // this form's key → English map, used as a fallback
}) {
    const tr = useMemo(() => E.makeTr(t, { ...E.FB_MESSAGES, ...messages }), [t, messages]);
    const effectiveUploadModule = uploadModule || config?.moduleCode || "WORKS";

    const [values, setValues] = useState(() => {
        const base = { ...E.initialValues(config), ...initialValues };
        if (!persistKey || readOnly) return base;
        const saved = loadPersistedForm(persistKey);
        return saved ? { ...base, ...saved } : base;
    });
    const [errors, setErrors] = useState({});
    const [warnings, setWarnings] = useState({});
    const [openSections, setOpenSections] = useState(() => {
        if (initialOpenSections === "all") return new Set(config.sections.map((s) => s.id));
        if (Array.isArray(initialOpenSections)) return new Set(initialOpenSections);
        return new Set([config.sections[0].id]);
    });
    const [collapsed, setCollapsed] = useState(() => new Set()); // collapsed repeat items (default: open)
    const [dirty, setDirty] = useState(false);
    const [busy, setBusy] = useState(false);
    const [formError, setFormError] = useState(null);
    const [focusTick, setFocusTick] = useState(0);
    const [activeStep, setActiveStep] = useState(0);
    const [previewFile, setPreviewFile] = useState(null);
    const busyRef = useRef(false);
    const rootRef = useRef(null);

    const clean = useMemo(() => E.cleanValues(config, values), [config, values]);
    const computed = useMemo(() => E.computeAll(config, clean), [config, clean]);
    const sectionOf = useMemo(() => {
        const m = {};
        config.sections.forEach((s) => s.fields.forEach((f) => { m[f.name] = s.id; }));
        return m;
    }, [config]);

    const totalErrorCount = Object.keys(errors).length;

    /* state changes */
    const dropKeys = (paths) => (m) => {
        const n = { ...m };
        paths.forEach((p) => delete n[p]);
        return n;
    };

    const setMany = useCallback((pairs) => {
        setValues((v) => pairs.reduce((acc, [p, val]) => E.setIn(acc, p, val), v));
        const paths = pairs.map((p) => p[0]);
        setErrors(dropKeys(paths));
        setWarnings(dropKeys(paths));
        setDirty(true);
    }, []);

    const addItem = useCallback((path, field) => {
        setValues((v) => E.setIn(v, path, [...(E.getIn(v, path) || []), E.newItem(field)]));
        setDirty(true);
    }, []);

    const removeItem = useCallback(
        (path, index, field, item) => {
            const hasNested = field.fields.some((f) => f.type === "repeat" && (item[f.name] || []).length > 0);
            if (hasNested && !window.confirm(tr("FB_CONFIRM_REMOVE", { item: tr(field.itemLabel || "FB_ITEM") }))) return;
            setValues((v) => E.setIn(v, path, (E.getIn(v, path) || []).filter((_, i) => i !== index)));
            // item numbers shift after a removal, so drop messages and panel state under this list
            const under = (p) => p.startsWith(`${path}.`);
            const prune = (m) => Object.fromEntries(Object.entries(m).filter(([p]) => !under(p)));
            setErrors(prune);
            setWarnings(prune);
            setCollapsed((s) => new Set([...s].filter((p) => !under(p))));
            setDirty(true);
        },
        [tr]
    );

    const toggleItem = useCallback(
        (p) => setCollapsed((s) => { const n = new Set(s); n.has(p) ? n.delete(p) : n.add(p); return n; }),
        []
    );
    const toggleSection = useCallback(
        (id) => setOpenSections((s) => { const n = new Set(s); n.has(id) ? n.delete(id) : n.add(id); return n; }),
        []
    );

    const jumpToSection = useCallback((id) => {
        setOpenSections((s) => new Set([...s, id]));
        requestAnimationFrame(() => {
            const el = rootRef.current?.querySelector(`#fb-sec-${id}`);
            el?.scrollIntoView?.({ behavior: "smooth", block: "start" });
        });
    }, []);

    const sectionErrorCounts = useMemo(() => {
        const counts = {};
        Object.keys(errors).forEach((p) => {
            const sid = sectionOf[E.topName(p)];
            if (sid) counts[sid] = (counts[sid] || 0) + 1;
        });
        return counts;
    }, [errors, sectionOf]);

    const validateField = useCallback(
        (field, scope) => {
            if (!validateOnBlur) return;
            const path = E.join(scope, field.name);
            const msg = E.validateSingleField(field, values, scope, tr, { validators });
            setErrors((prev) => {
                if (!msg) {
                    if (!(path in prev)) return prev;
                    const next = { ...prev };
                    delete next[path];
                    return next;
                }
                if (prev[path] === msg) return prev;
                return { ...prev, [path]: msg };
            });
        },
        [validateOnBlur, values, tr, validators]
    );

    const countErrors = useCallback(
        (prefix) => Object.keys(errors).filter((p) => p.startsWith(`${prefix}.`)).length,
        [errors]
    );

    /* auto-calculate day differences for fields configured with autoCalcDays: { from, to } */
    const autoCalcFields = useMemo(
        () => config.sections.flatMap((s) => s.fields).filter((f) => f.autoCalcDays?.from && f.autoCalcDays?.to),
        [config]
    );
    useEffect(() => {
        if (!autoCalcFields.length) return;
        const updates = [];
        autoCalcFields.forEach((f) => {
            const diff = E.daysBetween(values?.[f.autoCalcDays.from], values?.[f.autoCalcDays.to]);
            const nextVal = diff === "" ? "" : String(diff);
            if (String(values?.[f.name] ?? "") !== nextVal) {
                updates.push([f.name, nextVal]);
            }
        });
        if (updates.length) setMany(updates);
    }, [autoCalcFields, values, setMany]);

    /* auto-fill editable numeric fields configured with autoFillOffset: { from, add } when source changes */
    const autoFillOffsetFields = useMemo(
        () => config.sections.flatMap((s) => s.fields).filter((f) => f.autoFillOffset?.from),
        [config]
    );
    const lastAutoFillSourceRef = useRef({});
    useEffect(() => {
        if (!autoFillOffsetFields.length) return;
        const updates = [];
        autoFillOffsetFields.forEach((f) => {
            const srcKey = f.autoFillOffset.from;
            const rawSrc = values?.[srcKey];
            const prevSrc = lastAutoFillSourceRef.current[f.name];
            if (rawSrc === prevSrc) return;
            lastAutoFillSourceRef.current[f.name] = rawSrc;
            if (rawSrc !== undefined && rawSrc !== "" && !Number.isNaN(Number(rawSrc))) {
                const nextVal = String(Number(rawSrc) + (Number(f.autoFillOffset.add) || 0));
                if (String(values?.[f.name] ?? "") !== nextVal) {
                    updates.push([f.name, nextVal]);
                }
            }
        });
        if (updates.length) setMany(updates);
    }, [autoFillOffsetFields, values, setMany]);

    /* auto-copy editable fields configured with copyFrom: "sourceField" when source changes */
    const copyFromFields = useMemo(
        () => config.sections.flatMap((s) => s.fields).filter((f) => typeof f.copyFrom === "string" && f.copyFrom),
        [config]
    );
    const lastCopySourceRef = useRef({});
    useEffect(() => {
        if (!copyFromFields.length) return;
        const updates = [];
        copyFromFields.forEach((f) => {
            const rawSrc = values?.[f.copyFrom];
            if (rawSrc === lastCopySourceRef.current[f.name]) return;
            lastCopySourceRef.current[f.name] = rawSrc;
            if (rawSrc !== undefined && rawSrc !== "" && values?.[f.name] !== rawSrc) {
                updates.push([f.name, rawSrc]);
            }
        });
        if (updates.length) setMany(updates);
    }, [copyFromFields, values, setMany]);

    /* Persist form state to Digit.LocalStorage while editing; clear on SPA navigation away (survives page refresh) */
    useEffect(() => {
        if (!persistKey || readOnly) return undefined;
        const existingTimer = pendingClearTimers.get(persistKey);
        if (existingTimer) {
            clearTimeout(existingTimer);
            pendingClearTimers.delete(persistKey);
        }
        return () => {
            // Browser refresh does NOT run React unmount cleanup, so data survives reload.
            // SPA navigation DOES unmount; 50ms delay avoids clearing during React StrictMode double-mount.
            const timer = setTimeout(() => {
                pendingClearTimers.delete(persistKey);
                clearPersistedForm(persistKey);
            }, 50);
            pendingClearTimers.set(persistKey, timer);
        };
    }, [persistKey, readOnly]);

    useEffect(() => {
        if (!persistKey || readOnly || !dirty) return;
        savePersistedForm(persistKey, values, persistTtl);
    }, [persistKey, readOnly, dirty, values, persistTtl]);

    /* notify consumer when values change after mount */
    const didMountValuesRef = useRef(false);
    useEffect(() => {
        if (!didMountValuesRef.current) {
            didMountValuesRef.current = true;
            return;
        }
        onValuesChange?.(values);
    }, [values]); // eslint-disable-line react-hooks/exhaustive-deps

    /* warn before closing or refreshing the tab with unsaved changes */
    useEffect(() => {
        onDirtyChange?.(dirty);
        if (!dirty) return undefined;
        const h = (e) => { e.preventDefault(); e.returnValue = ""; };
        window.addEventListener("beforeunload", h);
        return () => window.removeEventListener("beforeunload", h);
    }, [dirty]); // eslint-disable-line react-hooks/exhaustive-deps

    /* after a failed submit: focus the first invalid field (panels are already open by then) */
    useEffect(() => {
        if (!focusTick) return;
        const el = rootRef.current?.querySelector('[data-error="true"]');
        if (!el) return;
        const target = el.querySelector("input,select,textarea,button") || el;
        target.scrollIntoView?.({ block: "center", behavior: "smooth" });
        target.focus?.({ preventScroll: true });
    }, [focusTick]);

    /* submit */
    const reveal = (all) => {
        const paths = Object.keys(all);
        setOpenSections((s) => new Set([...s, ...paths.map((p) => sectionOf[E.topName(p)]).filter(Boolean)]));
        setCollapsed((s) => {
            const n = new Set(s);
            paths.forEach((p) => E.ancestorItems(p).forEach((a) => n.delete(a)));
            return n;
        });
        const orphans = paths.filter((p) => !sectionOf[E.topName(p)]); // errors from validate() that match no field
        if (orphans.length) setFormError(orphans.map((p) => all[p]).join(" "));
        setFocusTick((n) => n + 1);
    };

    const handleSubmit = async (e) => {
        e?.preventDefault();
        if (busyRef.current) return; // ignore double clicks
        busyRef.current = true;
        setBusy(true);
        setFormError(null);
        try {
            const payload = E.cleanValues(config, values);
            const fieldErrors = E.validateFields(config, values, tr, { validators }); // 1. rules declared in the JSON

            let result;
            try {
                // 2. rules written in code (gets `t` for its messages)
                result = (await validate?.(payload, { hasFieldErrors: Object.keys(fieldErrors).length > 0, t: tr })) || {};
            } catch (err) {
                setFormError(tr("FB_ERR_VALIDATE_FAILED"));
                return;
            }

            const all = { ...result.errors, ...fieldErrors }; // field-level message wins on the same path
            setErrors(all);
            setWarnings(result.warnings || {});
            if (Object.keys(all).length) {
                reveal(all);
                return;
            }

            try {
                await onSubmit(payload, { warnings: result.warnings || {} });
                if (persistKey) clearPersistedForm(persistKey);
                setDirty(false);
            } catch (err) {
                if (err?.cancelled) return;
                setFormError(E.extractApiError(err, tr("FB_ERR_SUBMIT_FAILED")));
            }
        } finally {
            busyRef.current = false;
            setBusy(false);
        }
    };

    useImperativeHandle(
        apiRef,
        () => ({
            getValues: () => values,
            getCleanValues: () => clean,
            setValues: setMany,
            validate: () => E.validateFields(config, values, tr, { validators }),
            submit: () => handleSubmit(),
            clearPersisted: () => clearPersistedForm(persistKey),
            reset: () => {
                if (persistKey) clearPersistedForm(persistKey);
                setValues({ ...E.initialValues(config), ...initialValues });
                setErrors({});
                setWarnings({});
                setDirty(false);
            },
        }),
        [values, clean, setMany, config, tr, validators, initialValues, persistKey] // eslint-disable-line react-hooks/exhaustive-deps
    );

    const visibleSections = useMemo(
        () => config.sections.filter((s) => E.isVisible(s, values, "")),
        [config, values]
    );
    const isWizard = layout === "wizard";
    const safeStep = Math.min(activeStep, Math.max(0, visibleSections.length - 1));

    const goToWizardStep = useCallback(
        (targetIdx) => {
            if (targetIdx > safeStep) {
                const curSec = visibleSections[safeStep];
                const stepErrs = E.validateSection(curSec, values, tr, { validators });
                if (Object.keys(stepErrs).length > 0) {
                    setErrors((prev) => ({ ...prev, ...stepErrs }));
                    setFocusTick((n) => n + 1);
                    return;
                }
            }
            setActiveStep(Math.max(0, Math.min(targetIdx, visibleSections.length - 1)));
        },
        [safeStep, visibleSections, values, tr, validators]
    );

    const handleSaveDraftClick = async () => {
        if (!onSaveDraft || busyRef.current) return;
        busyRef.current = true;
        setBusy(true);
        setFormError(null);
        try {
            await onSaveDraft(clean);
            setDirty(false);
        } catch (err) {
            setFormError(E.extractApiError(err, tr("FB_ERR_SUBMIT_FAILED")));
        } finally {
            busyRef.current = false;
            setBusy(false);
        }
    };

    const ctx = useMemo(
        () => ({
            values, clean, computed, errors, warnings, collapsed, readOnly, disabledFields, fieldBadges, loadOptions, tr, tableRules, customFields,
            uploadModule: effectiveUploadModule, onUploadFile, onPreviewFile: setPreviewFile, validateField,
            setMany, addItem, removeItem, toggleItem, countErrors,
        }),
        [values, clean, computed, errors, warnings, collapsed, readOnly, disabledFields, fieldBadges, loadOptions, tr, tableRules, customFields, effectiveUploadModule, onUploadFile, validateField, setMany, addItem, removeItem, toggleItem, countErrors]
    );

    return (
        <Ctx.Provider value={ctx}>
            <form className="fb" ref={rootRef} onSubmit={handleSubmit} noValidate>
                {/* Hero Header Card */}
                {(showHeader || showStepper) && (
                    <div className="fb-hero">
                        {showHeader && (
                            <div className="fb-head">
                                <div className="fb-head__titles">
                                    <h1 className="fb-title">{tr(config.title)}</h1>
                                    <p className="fb-subtitle">
                                        {tr("FB_SUBTITLE").split("{req}").map((part, idx, arr) => (
                                            <React.Fragment key={idx}>
                                                {part}
                                                {idx < arr.length - 1 && <span className="fb-req">*</span>}
                                            </React.Fragment>
                                        ))}
                                    </p>
                                </div>
                                {!isWizard && (
                                    <div className="fb-head__actions">
                                        <button
                                            type="button"
                                            className="fb-btn fb-btn--ghost"
                                            onClick={() => setOpenSections(new Set(visibleSections.map((s) => s.id)))}
                                        >
                                            {tr("FB_EXPAND_ALL")}
                                        </button>
                                        <button
                                            type="button"
                                            className="fb-btn fb-btn--ghost"
                                            onClick={() => setOpenSections(new Set())}
                                        >
                                            {tr("FB_COLLAPSE_ALL")}
                                        </button>
                                    </div>
                                )}
                            </div>
                        )}

                        {/* Interactive Section Stepper / Quick Jump */}
                        {showStepper && (
                            <nav className="fb-stepper" aria-label="Form sections">
                                {visibleSections.map((s, i) => {
                                    const secErrors = sectionErrorCounts[s.id] || 0;
                                    const isActive = isWizard ? i === safeStep : openSections.has(s.id);
                                    const isDone = isWizard && i < safeStep && secErrors === 0;
                                    return (
                                        <button
                                            key={s.id}
                                            type="button"
                                            className={`fb-step ${isActive ? "is-active" : ""} ${isDone ? "is-done" : ""} ${secErrors > 0 ? "has-error" : ""}`}
                                            onClick={() => (isWizard ? goToWizardStep(i) : jumpToSection(s.id))}
                                        >
                                            <span className="fb-step__num">{i + 1}</span>
                                            <span className="fb-step__label">{tr(s.title)}</span>
                                            {secErrors > 0 && <span className="fb-step__err">{secErrors}</span>}
                                        </button>
                                    );
                                })}
                            </nav>
                        )}
                    </div>
                )}

                {/* Sections */}
                <div className="fb-sections">
                    {(isWizard ? (visibleSections[safeStep] ? [[visibleSections[safeStep], safeStep]] : []) : visibleSections.map((s, i) => [s, i])).map(([s, i]) => {
                        const secErrors = sectionErrorCounts[s.id] || 0;
                        const prevSec = visibleSections[i - 1];
                        const nextSec = visibleSections[i + 1];
                        return (
                            <Panel
                                key={s.id}
                                id={`fb-sec-${s.id}`}
                                order={i + 1}
                                title={tr(s.title)}
                                open={isWizard ? true : openSections.has(s.id)}
                                onToggle={() => !isWizard && toggleSection(s.id)}
                                errorCount={secErrors}
                                footer={
                                    isWizard ? (
                                        <div className="fb-wizard-nav">
                                            {prevSec ? (
                                                <button
                                                    type="button"
                                                    className="fb-btn fb-btn--ghost fb-btn--sm"
                                                    onClick={() => goToWizardStep(i - 1)}
                                                >
                                                    {tr("FB_PREV")}
                                                </button>
                                            ) : <span />}
                                            {nextSec && (
                                                <button
                                                    type="button"
                                                    className="fb-btn fb-btn--primary fb-btn--sm"
                                                    onClick={() => goToWizardStep(i + 1)}
                                                >
                                                    {tr("FB_NEXT", { title: tr(nextSec.title) })}
                                                </button>
                                            )}
                                        </div>
                                    ) : nextSec ? (
                                        <button
                                            type="button"
                                            className={`fb-btn fb-btn--sm ${
                                                s.nextReadyWhen && E.check(s.nextReadyWhen, values, "")
                                                    ? "fb-btn--primary"
                                                    : "fb-btn--ghost"
                                            }`}
                                            onClick={() => jumpToSection(nextSec.id)}
                                        >
                                            <span>{tr("FB_NEXT", { title: tr(nextSec.title) })}</span>
                                            <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2.2" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
                                                <polyline points="9 18 15 12 9 6" />
                                            </svg>
                                        </button>
                                    ) : null
                                }
                            >
                                <FieldGrid fields={s.fields} scope="" columns={s.columns} />
                            </Panel>
                        );
                    })}
                </div>

                {/* Sticky Action Bar */}
                {!readOnly && (
                    <div className="fb-footer">
                        <div className="fb-footer__status">
                            {formError && <p className="fb-error" role="alert">{formError}</p>}
                            {!formError && totalErrorCount > 0 && (
                                <p className="fb-error" role="alert">
                                    {tr(totalErrorCount === 1 ? "FB_RESOLVE_ONE" : "FB_RESOLVE_MANY", { count: totalErrorCount })}
                                </p>
                            )}
                        </div>
                        <div className="fb-footer__actions">
                            {footerExtraActions}
                            {onCancel && (
                                <button
                                    type="button"
                                    className="fb-btn fb-btn--ghost"
                                    onClick={() => {
                                        if (persistKey) clearPersistedForm(persistKey);
                                        onCancel();
                                    }}
                                    disabled={busy}
                                >
                                    {tr("FB_CANCEL")}
                                </button>
                            )}
                            {/* {onSaveDraft && (
                                <button type="button" className="fb-btn fb-btn--secondary" onClick={handleSaveDraftClick} disabled={busy}>
                                    {tr(config.draftLabel || "FB_SAVE_DRAFT")}
                                </button>
                            )} */}
                            {(!isWizard || safeStep === visibleSections.length - 1) && (
                                <button type="submit" className="fb-btn fb-btn--primary" disabled={busy}>
                                    {busy ? tr("FB_SUBMITTING") : tr(config.submitLabel || "FB_SUBMIT")}
                                </button>
                            )}
                        </div>
                    </div>
                )}
            </form>
            <DocumentPreviewModal file={previewFile} onClose={() => setPreviewFile(null)} tr={tr} />
        </Ctx.Provider>
    );
}
