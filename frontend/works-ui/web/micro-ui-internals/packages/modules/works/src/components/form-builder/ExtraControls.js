import React, { useEffect, useMemo, useRef, useState } from "react";
import * as E from "./formEngine";
import { useOptions } from "./useOption";

/* ───────── Multi-Select with Chips ───────── */
export function MultiSelectControl({ field, id, value, onChange, onBlur, disabled, scope, ctx }) {
    const { values, loadOptions, tr } = ctx;
    const { options, loading, waiting } = useOptions(field, values, scope, loadOptions);
    const [open, setOpen] = useState(false);
    const [query, setQuery] = useState("");
    const wrapRef = useRef(null);
    const selected = Array.isArray(value) ? value : [];

    useEffect(() => {
        if (!open) return undefined;
        const onDocClick = (e) => {
            if (wrapRef.current && !wrapRef.current.contains(e.target)) {
                setOpen(false);
                onBlur?.();
            }
        };
        document.addEventListener("mousedown", onDocClick);
        return () => document.removeEventListener("mousedown", onDocClick);
    }, [open, onBlur]);

    const filtered = useMemo(() => {
        const q = query.trim().toLowerCase();
        if (!q) return options;
        return options.filter((o) => tr(o.label).toLowerCase().includes(q) || String(o.value).toLowerCase().includes(q));
    }, [options, query, tr]);

    const labelOf = (v) => {
        const opt = options.find((o) => o.value === v);
        return opt ? tr(opt.label) : v;
    };

    const toggleVal = (v) => {
        if (disabled) return;
        const next = selected.includes(v) ? selected.filter((x) => x !== v) : [...selected, v];
        onChange(next);
    };

    return (
        <div className={`fb-combo ${disabled ? "is-disabled" : ""}`} ref={wrapRef}>
            <div
                id={id}
                role="combobox"
                aria-expanded={open}
                tabIndex={disabled ? -1 : 0}
                className="fb-input fb-multiselect__trigger"
                onClick={() => !disabled && !waiting && setOpen((o) => !o)}
                onKeyDown={(e) => {
                    if (e.key === "Escape") setOpen(false);
                    if (e.key === "Enter" || e.key === " ") {
                        e.preventDefault();
                        if (!disabled && !waiting) setOpen((o) => !o);
                    }
                }}
            >
                {selected.length === 0 ? (
                    <span className="fb-combo__placeholder">
                        {waiting ? tr("FB_SELECT_PARENT") : loading ? tr("FB_LOADING") : tr(field.placeholder || "FB_SELECT")}
                    </span>
                ) : (
                    <div className="fb-chips">
                        {selected.map((v) => (
                            <span key={v} className="fb-chip">
                                <span>{labelOf(v)}</span>
                                {!disabled && (
                                    <button
                                        type="button"
                                        className="fb-chip__remove"
                                        aria-label={`Remove ${labelOf(v)}`}
                                        onClick={(e) => {
                                            e.stopPropagation();
                                            toggleVal(v);
                                        }}
                                    >
                                        ×
                                    </button>
                                )}
                            </span>
                        ))}
                    </div>
                )}
            </div>

            {open && !disabled && (
                <div className="fb-combo__menu">
                    <input
                        type="text"
                        className="fb-input fb-combo__search"
                        placeholder={tr("FB_SEARCH_PLACEHOLDER")}
                        value={query}
                        autoFocus
                        onChange={(e) => setQuery(e.target.value)}
                    />
                    <div className="fb-combo__list" role="listbox" aria-multiselectable="true">
                        {filtered.length === 0 ? (
                            <div className="fb-combo__empty">{tr("FB_NO_OPTIONS")}</div>
                        ) : (
                            filtered.map((o) => {
                                const isSel = selected.includes(o.value);
                                return (
                                    <label key={o.value} className={`fb-combo__opt ${isSel ? "is-selected" : ""} ${o.disabled ? "is-disabled" : ""}`}>
                                        <input
                                            type="checkbox"
                                            disabled={!!o.disabled}
                                            checked={isSel}
                                            onChange={() => !o.disabled && toggleVal(o.value)}
                                        />
                                        <span>{tr(o.label)}</span>
                                    </label>
                                );
                            })
                        )}
                    </div>
                </div>
            )}
        </div>
    );
}

/* ───────── Searchable Select / Autocomplete ───────── */
export function SearchableSelectControl({ field, id, value, onChange, onBlur, disabled, scope, ctx }) {
    const { values, loadOptions, tr, setMany } = ctx;
    const { options, loading, waiting } = useOptions(field, values, scope, loadOptions);
    const [open, setOpen] = useState(false);
    const [query, setQuery] = useState("");
    const wrapRef = useRef(null);

    const selectedOpt = useMemo(() => options.find((o) => o.value === value), [options, value]);

    useEffect(() => {
        if (!open) return undefined;
        const onDocClick = (e) => {
            if (wrapRef.current && !wrapRef.current.contains(e.target)) {
                setOpen(false);
                setQuery("");
                onBlur?.();
            }
        };
        document.addEventListener("mousedown", onDocClick);
        return () => document.removeEventListener("mousedown", onDocClick);
    }, [open, onBlur]);

    const filtered = useMemo(() => {
        const q = query.trim().toLowerCase();
        if (!q) return options;
        return options.filter((o) => tr(o.label).toLowerCase().includes(q) || String(o.value).toLowerCase().includes(q));
    }, [options, query, tr]);

    const pick = (opt) => {
        onChange(opt ? opt.value : "");
        if (opt && field.copyMap && typeof field.copyMap === "object") {
            const pairs = Object.entries(field.copyMap)
                .filter(([, srcProp]) => opt[srcProp] !== undefined)
                .map(([targetField, srcProp]) => [E.join(scope, targetField), opt[srcProp]]);
            if (pairs.length) setMany(pairs);
        }
        setOpen(false);
        setQuery("");
    };

    return (
        <div className={`fb-combo ${disabled ? "is-disabled" : ""}`} ref={wrapRef}>
            <div className="fb-combo__input-wrap">
                <input
                    id={id}
                    type="text"
                    className="fb-input"
                    disabled={disabled || waiting || loading}
                    placeholder={
                        waiting
                            ? tr("FB_SELECT_PARENT")
                            : loading
                            ? tr("FB_LOADING")
                            : tr(field.placeholder || "FB_SEARCH_PLACEHOLDER")
                    }
                    value={open ? query : selectedOpt ? tr(selectedOpt.label) : value ?? ""}
                    onFocus={() => {
                        if (!disabled && !waiting) {
                            setOpen(true);
                            setQuery("");
                        }
                    }}
                    onChange={(e) => {
                        setQuery(e.target.value);
                        if (!open) setOpen(true);
                    }}
                    onKeyDown={(e) => {
                        if (e.key === "Escape") {
                            setOpen(false);
                            setQuery("");
                        }
                    }}
                />
                {!disabled && value && (
                    <button
                        type="button"
                        className="fb-combo__clear"
                        aria-label="Clear"
                        onClick={() => pick(null)}
                    >
                        ×
                    </button>
                )}
            </div>

            {open && !disabled && (
                <div className="fb-combo__menu">
                    <div className="fb-combo__list" role="listbox">
                        {filtered.length === 0 ? (
                            <div className="fb-combo__empty">{tr("FB_NO_OPTIONS")}</div>
                        ) : (
                            filtered.map((o) => (
                                <button
                                    key={o.value}
                                    type="button"
                                    role="option"
                                    aria-selected={o.value === value}
                                    disabled={!!o.disabled}
                                    className={`fb-combo__opt fb-combo__opt--btn ${o.value === value ? "is-selected" : ""}`}
                                    onClick={() => !o.disabled && pick(o)}
                                >
                                    <span>{tr(o.label)}</span>
                                </button>
                            ))
                        )}
                    </div>
                </div>
            )}
        </div>
    );
}

/* ───────── Checkbox Group ───────── */
export function CheckboxGroupControl({ field, value, onChange, onBlur, disabled, scope, ctx }) {
    const { values, loadOptions, tr } = ctx;
    const { options, loading, waiting } = useOptions(field, values, scope, loadOptions);
    const selected = Array.isArray(value) ? value : [];

    if (waiting) return <p className="fb-hint">{tr("FB_SELECT_PARENT")}</p>;
    if (loading) return <p className="fb-hint">{tr("FB_LOADING")}</p>;

    const toggle = (v) => {
        const next = selected.includes(v) ? selected.filter((x) => x !== v) : [...selected, v];
        onChange(next);
    };

    return (
        <div className="fb-radios" role="group" onBlur={onBlur}>
            {options.map((o) => {
                const isChecked = selected.includes(o.value);
                const optDisabled = disabled || Boolean(o.disabled);
                return (
                    <label
                        key={o.value}
                        className={`fb-radio ${isChecked ? "is-checked" : ""} ${optDisabled ? "is-disabled" : ""}`}
                    >
                        <input
                            type="checkbox"
                            disabled={optDisabled}
                            checked={isChecked}
                            onChange={() => !optDisabled && toggle(o.value)}
                        />
                        <span>{tr(o.label)}</span>
                    </label>
                );
            })}
        </div>
    );
}

/* ───────── Toggle / Switch ───────── */
export function ToggleControl({ field, id, value, onChange, onBlur, disabled, tr }) {
    const checked = Boolean(value);
    return (
        <div className={`fb-toggle-wrap ${disabled ? "is-disabled" : ""}`}>
            <button
                id={id}
                type="button"
                role="switch"
                aria-checked={checked}
                disabled={disabled}
                className={`fb-toggle ${checked ? "is-on" : ""}`}
                onClick={() => onChange(!checked)}
                onBlur={onBlur}
            >
                <span className="fb-toggle__thumb" />
            </button>
            <span className="fb-toggle__label">
                {checked ? tr(field.onLabel || "FB_YES") : tr(field.offLabel || "FB_NO")}
            </span>
        </div>
    );
}

/* ───────── Decimal / Percentage ───────── */
export function DecimalControl({ field, base, value, onChange, onBlur }) {
    const decimals = field.decimals ?? 2;
    const regex = new RegExp(`^\\d*(\\.\\d{0,${decimals}})?$`);
    const suffix = field.suffix ?? (field.type === "percentage" ? "%" : "");
    const prefix = field.prefix ?? "";

    return (
        <div className="fb-affix-wrap">
            {prefix && <span className="fb-affix fb-affix--prefix" aria-hidden="true">{prefix}</span>}
            <input
                {...base}
                className={`fb-input ${prefix ? "has-prefix" : ""} ${suffix ? "has-suffix" : ""}`}
                type="text"
                inputMode="decimal"
                placeholder={field.placeholder || (field.type === "percentage" ? "0–100" : "0.00")}
                value={value ?? ""}
                onBlur={onBlur}
                onChange={(e) => {
                    if (regex.test(e.target.value)) onChange(e.target.value);
                }}
            />
            {suffix && <span className="fb-affix fb-affix--suffix" aria-hidden="true">{suffix}</span>}
        </div>
    );
}

/* ───────── Phone (+91 prefix, 10-digit numeric) ───────── */
export function PhoneControl({ field, base, value, onChange, onBlur }) {
    const code = field.countryCode || "+91";
    const maxLen = field.maxLength || 10;
    return (
        <div className="fb-affix-wrap">
            <span className="fb-affix fb-affix--prefix" aria-hidden="true">{code}</span>
            <input
                {...base}
                className="fb-input has-prefix"
                type="tel"
                inputMode="tel"
                maxLength={maxLen}
                placeholder={field.placeholder || "9876543210"}
                value={value ?? ""}
                onBlur={onBlur}
                onChange={(e) => {
                    if (/^\d*$/.test(e.target.value)) onChange(e.target.value);
                }}
            />
        </div>
    );
}

/* ───────── Email ───────── */
export function EmailControl({ field, base, value, onChange, onBlur, tr }) {
    return (
        <input
            {...base}
            type="email"
            placeholder={field.placeholder ? tr(field.placeholder) : "name@example.com"}
            value={value ?? ""}
            onChange={(e) => onChange(e.target.value)}
            onBlur={(e) => {
                const trimmed = String(e.target.value || "").trim().toLowerCase();
                if (trimmed !== value) onChange(trimmed);
                onBlur?.();
            }}
        />
    );
}

/* ───────── Location / GIS Coordinates ───────── */
export function LocationControl({ field, value, onChange, onBlur, disabled, tr }) {
    const [locating, setLocating] = useState(false);
    const [geoErr, setGeoErr] = useState("");
    const lat = value?.lat ?? "";
    const lng = value?.lng ?? "";

    const handleLocate = () => {
        if (disabled || !navigator?.geolocation) {
            setGeoErr("Geolocation is not supported by this browser.");
            return;
        }
        setGeoErr("");
        setLocating(true);
        navigator.geolocation.getCurrentPosition(
            (pos) => {
                onChange({
                    lat: pos.coords.latitude.toFixed(6),
                    lng: pos.coords.longitude.toFixed(6),
                });
                setLocating(false);
            },
            (err) => {
                setGeoErr(err?.message || "Unable to fetch current location.");
                setLocating(false);
            },
            { enableHighAccuracy: true, timeout: 10000 }
        );
    };

    return (
        <div className="fb-location" onBlur={onBlur}>
            <div className="fb-location__inputs">
                <input
                    type="text"
                    inputMode="decimal"
                    className="fb-input"
                    disabled={disabled}
                    placeholder={tr("FB_LAT")}
                    aria-label={tr("FB_LAT")}
                    value={lat}
                    onChange={(e) => {
                        if (/^-?\d*(\.\d*)?$/.test(e.target.value)) onChange({ ...value, lat: e.target.value });
                    }}
                />
                <input
                    type="text"
                    inputMode="decimal"
                    className="fb-input"
                    disabled={disabled}
                    placeholder={tr("FB_LNG")}
                    aria-label={tr("FB_LNG")}
                    value={lng}
                    onChange={(e) => {
                        if (/^-?\d*(\.\d*)?$/.test(e.target.value)) onChange({ ...value, lng: e.target.value });
                    }}
                />
                {!disabled && (
                    <button
                        type="button"
                        className="fb-btn fb-btn--secondary fb-btn--sm"
                        disabled={locating}
                        onClick={handleLocate}
                    >
                        {locating ? tr("FB_LOADING") : tr("FB_USE_MY_LOCATION")}
                    </button>
                )}
            </div>
            {lat !== "" && lng !== "" && (
                <a
                    className="fb-hint fb-location__link"
                    href={`https://www.google.com/maps?q=${encodeURIComponent(`${lat},${lng}`)}`}
                    target="_blank"
                    rel="noreferrer"
                >
                    View on Google Maps ({lat}, {lng})
                </a>
            )}
            {geoErr && <p className="fb-error" role="alert">{geoErr}</p>}
        </div>
    );
}

/* ───────── Display-Only Layout Blocks ───────── */
export function DisplayBlock({ field, scope, ctx }) {
    const { values, tr } = ctx;

    if (field.type === "divider") {
        return <hr className="fb-divider fb-field--span" style={{ "--fb-span": 2 }} />;
    }

    if (field.type === "sectionHeader") {
        return (
            <div className="fb-subhead fb-field--span" style={{ "--fb-span": 2 }}>
                <h3 className="fb-subhead__title">{tr(field.label)}</h3>
                {field.subtitle && <p className="fb-subhead__sub">{tr(field.subtitle)}</p>}
            </div>
        );
    }

    if (field.type === "infoBanner") {
        const tone = field.tone || "info";
        const body = field.text ? E.fill(tr(field.text), values, scope) : tr(field.label);
        return (
            <div className={`fb-banner fb-banner--${tone} fb-field--span`} style={{ "--fb-span": 2 }} role="status">
                {field.title && <strong className="fb-banner__title">{tr(field.title)}</strong>}
                <span>{body}</span>
            </div>
        );
    }

    if (field.type === "keyValue") {
        const items = field.items || [];
        return (
            <div className="fb-kv-strip fb-field--span" style={{ "--fb-span": 2 }}>
                {field.label && <div className="fb-kv-strip__heading">{tr(field.label)}</div>}
                <div className="fb-kv-strip__grid">
                    {items.map((it, idx) => {
                        const raw = it.field ? E.lookup(values, scope, it.field) : it.value;
                        const display =
                            raw == null || raw === ""
                                ? "—"
                                : it.format === "currency"
                                ? E.formatINR(E.toPaise(raw) || 0)
                                : String(raw);
                        return (
                            <div key={it.label || idx} className="fb-kv-strip__item">
                                <span className="fb-kv-strip__label">{tr(it.label)}</span>
                                <span className="fb-kv-strip__val">{display}</span>
                            </div>
                        );
                    })}
                </div>
            </div>
        );
    }

    return null;
}
