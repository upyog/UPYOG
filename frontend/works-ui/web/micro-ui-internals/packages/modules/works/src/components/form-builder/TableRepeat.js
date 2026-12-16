import React, { useEffect, useMemo, useRef, useState } from "react";
import * as E from "./formEngine";

/**
 * 100% generic, schema-driven table renderer for any `type: "repeat"` field with `layout: "table"`.
 * - Renders columns directly from `field.fields` (`text`, `select`, `amount`, `integer`, `date`).
 * - Loads static or async MDMS `options` for any column that declares `options` (renders `<select>`
 *   for `type: "select"`, or `<datalist>` autocomplete for `type: "text"`).
 * - Supports `disabledWhen` per column cell and `initialRows` / `min` / `max`.
 * - Supports optional domain plugins via `ctx.tableRules[field.name]` (`analyze`, `onCellChange`,
 *   `hint`, `showFlagsColumn`) without coupling form-builder to any specific feature.
 */
export default function TableRepeat({ field, scope, ctx }) {
  const path = E.join(scope, field.name);
  const rawItems = E.getIn(ctx.values, path) || [];
  const items = rawItems;
  const columns = field.fields || [];
  const min = field.min ?? 1;
  const max = field.max ?? 20;
  const canAdd = !ctx.readOnly && items.length < max;
  const canRemove = !ctx.readOnly && items.length > min;
  const error = ctx.errors[path];
  const rule = ctx.tableRules?.[field.name] || null;

  // Load options for every column that specifies `options` (static array or async MDMS spec)
  const [colOptions, setColOptions] = useState({});
  useEffect(() => {
    let alive = true;
    const optionCols = columns.filter((col) => col.options);
    if (optionCols.length === 0) return undefined;

    (async () => {
      const next = {};
      await Promise.all(
        optionCols.map(async (col) => {
          if (Array.isArray(col.options)) {
            next[col.name] = col.options;
          } else if (typeof ctx.loadOptions === "function") {
            try {
              next[col.name] = (await ctx.loadOptions(col.options, ctx.values)) || [];
            } catch {
              next[col.name] = [];
            }
          }
        })
      );
      if (alive) setColOptions(next);
    })();

    return () => {
      alive = false;
    };
  }, [columns, ctx.loadOptions]); // eslint-disable-line react-hooks/exhaustive-deps

  // Pad initialRows (e.g. 3) when first mounted with fewer rows
  const initializedRef = useRef(false);
  useEffect(() => {
    const targetInit = field.initialRows || 0;
    if (!initializedRef.current && targetInit > 0 && rawItems.length < targetInit) {
      initializedRef.current = true;
      const padded = [...rawItems];
      while (padded.length < targetInit) {
        padded.push(E.newItem(field));
      }
      ctx.setMany([[path, padded]]);
    }
  }, [field, path, rawItems, ctx]);

  // Run optional pluggable domain analysis (flags, highlight row, readout, tie-break, auto-sync)
  const analysis = useMemo(
    () => (rule?.analyze ? rule.analyze(items, ctx, colOptions) : null),
    [rule, items, ctx, colOptions]
  );

  // Apply pluggable auto-sync updates only when syncKey changes
  const lastSyncKeyRef = useRef("");
  useEffect(() => {
    if (!analysis || !analysis.syncUpdates) return;
    if (analysis.syncKey === lastSyncKeyRef.current) return;
    lastSyncKeyRef.current = analysis.syncKey;
    if (analysis.syncUpdates.length > 0) {
      ctx.setMany(analysis.syncUpdates);
    }
  }, [analysis, ctx]);

  const handleCellChange = (rowIdx, colName, val, row) => {
    const extraPairs = rule?.onCellChange
      ? rule.onCellChange(rowIdx, colName, val, row, ctx, colOptions, path) || []
      : [];
    ctx.setMany([[`${path}.${rowIdx}.${colName}`, val], ...extraPairs]);
  };

  const titleText = field.tableTitle
    ? ctx.tr(field.tableTitle)
    : field.itemLabel
    ? `${ctx.tr(field.itemLabel)}s`
    : field.name;
  const addText = field.addLabel ? ctx.tr(field.addLabel) : ctx.tr("FB_ADD", { item: titleText });
  const hintText =
    typeof rule?.hint === "function"
      ? rule.hint({ field, ctx, items })
      : field.hint
      ? ctx.tr(field.hint)
      : "";
  const showFlags = Boolean(rule?.showFlagsColumn || analysis?.rowFlags);

  return (
    <div className="fb-repeat fb-field--span" style={{ "--fb-span": 2 }}>
      <div className="fb-repeat__head">
        <div className="fb-repeat__title">
          <span>{titleText}</span>
          {min > 0 && <span className="fb-req"> *</span>}
          <span className="fb-repeat__count">{items.length}</span>
        </div>
        {canAdd && (
          <button
            type="button"
            className="fb-btn fb-btn--secondary fb-btn--sm"
            onClick={() => ctx.addItem(path, field)}
          >
            + {addText}
          </button>
        )}
      </div>

      {hintText && (
        <p className="fb-hint" style={{ marginTop: 0 }}>
          {hintText}
        </p>
      )}

      {/* Render shared datalists for any non-unique `type: "text"` column that has options */}
      {columns
        .filter(
          (col) =>
            col.type === "text" &&
            !col.unique &&
            col.options &&
            (colOptions[col.name] || []).length > 0
        )
        .map((col) => (
          <datalist key={col.name} id={`fb-dl-${field.name}-${col.name}`}>
            {(colOptions[col.name] || []).map((o) => (
              <option key={o.value} value={o.label} />
            ))}
          </datalist>
        ))}

      <div className="moe-table-wrap">
        <table className="moe-table">
          <thead>
            <tr>
              <th style={{ width: 38 }}>#</th>
              {columns.map((col) => (
                <th key={col.name} style={col.width ? { width: col.width } : undefined}>
                  {ctx.tr(col.label || col.name)}
                </th>
              ))}
              {showFlags && <th>{ctx.tr("FB_FLAGS", "Flags")}</th>}
              <th style={{ width: 48 }} />
            </tr>
          </thead>
          <tbody>
            {items.map((row, idx) => {
              const rowScope = `${path}.${idx}`;
              const isHighlighted = analysis?.highlightRowIndex === idx;
              const flags = analysis?.rowFlags?.[idx] || [];

              return (
                <tr key={idx} className={isHighlighted ? "is-l1-row" : ""}>
                  <td style={{ fontWeight: 600 }}>{idx + 1}</td>
                  {columns.map((col) => {
                    const cellPath = `${rowScope}.${col.name}`;
                    const cellErr = ctx.errors[cellPath];
                    const cellVal = row?.[col.name] ?? col.default ?? "";
                    const cellDisabled =
                      ctx.readOnly ||
                      Boolean(col.readOnly) ||
                      (col.disabledWhen ? E.check(col.disabledWhen, ctx.values, rowScope) : false);
                    const opts = colOptions[col.name] || [];
                    const usedInOtherRows = col.unique
                      ? new Set(
                          items
                            .filter((_, i) => i !== idx)
                            .map((r) => String(r?.[col.name] || "").trim().toLowerCase())
                            .filter(Boolean)
                        )
                      : null;
                    const rowOpts = usedInOtherRows
                      ? opts.filter((o) => {
                          const v = String(o.value || "").trim().toLowerCase();
                          const l = String(o.label || "").trim().toLowerCase();
                          return !usedInOtherRows.has(v) && !usedInOtherRows.has(l);
                        })
                      : opts;

                    let control;
                    if (col.type === "select") {
                      control = (
                        <select
                          className="fb-input fb-select"
                          disabled={cellDisabled}
                          value={cellVal}
                          onChange={(e) => handleCellChange(idx, col.name, e.target.value, row)}
                        >
                          {!col.default && <option value="">-- Select --</option>}
                          {rowOpts.map((o) => (
                            <option key={o.value} value={o.value} disabled={Boolean(o.disabled)}>
                              {o.label}
                            </option>
                          ))}
                        </select>
                      );
                    } else if (col.type === "amount") {
                      control = (
                        <input
                          type="text"
                          inputMode="decimal"
                          className="fb-input"
                          disabled={cellDisabled}
                          placeholder="0.00"
                          value={cellVal}
                          onChange={(e) => {
                            if (/^\d*(\.\d{0,2})?$/.test(e.target.value)) {
                              handleCellChange(idx, col.name, e.target.value, row);
                            }
                          }}
                        />
                      );
                    } else if (col.type === "integer") {
                      control = (
                        <input
                          type="text"
                          inputMode="numeric"
                          className="fb-input"
                          disabled={cellDisabled}
                          value={cellVal}
                          onChange={(e) => {
                            if (/^\d*$/.test(e.target.value)) {
                              handleCellChange(idx, col.name, e.target.value, row);
                            }
                          }}
                        />
                      );
                    } else if (col.type === "date") {
                      control = (
                        <input
                          type="date"
                          className="fb-input"
                          disabled={cellDisabled}
                          value={cellVal}
                          onChange={(e) => handleCellChange(idx, col.name, e.target.value, row)}
                        />
                      );
                    } else {
                      const dlId =
                        opts.length > 0
                          ? col.unique
                            ? `fb-dl-${field.name}-${col.name}-${idx}`
                            : `fb-dl-${field.name}-${col.name}`
                          : undefined;
                      control = (
                        <>
                          <input
                            type="text"
                            list={dlId}
                            className="fb-input"
                            disabled={cellDisabled}
                            placeholder={
                              cellDisabled
                                ? "—"
                                : col.placeholder
                                ? ctx.tr(col.placeholder)
                                : ctx.tr(col.label || col.name)
                            }
                            value={cellDisabled ? "" : cellVal}
                            onChange={(e) => handleCellChange(idx, col.name, e.target.value, row)}
                          />
                          {col.unique && opts.length > 0 && (
                            <datalist id={dlId}>
                              {rowOpts.map((o) => (
                                <option key={o.value} value={o.label} />
                              ))}
                            </datalist>
                          )}
                        </>
                      );
                    }

                    return (
                      <td key={col.name}>
                        {control}
                        {cellErr && (
                          <div className="fb-error" style={{ marginTop: 4 }}>
                            {cellErr}
                          </div>
                        )}
                      </td>
                    );
                  })}

                  {showFlags && (
                    <td>
                      <div style={{ display: "flex", flexWrap: "wrap", gap: 4 }}>
                        {flags.map((fl, fi) => (
                          <span key={fi} className={`moe-flag ${fl.cls}`}>
                            {fl.label}
                          </span>
                        ))}
                      </div>
                    </td>
                  )}

                  <td>
                    {canRemove && (
                      <button
                        type="button"
                        className="fb-link-danger"
                        title={ctx.tr("FB_REMOVE")}
                        onClick={() => ctx.removeItem(path, idx, field, row)}
                      >
                        ✕
                      </button>
                    )}
                  </td>
                </tr>
              );
            })}
          </tbody>
        </table>
      </div>

      {/* Optional readout & tie-break selector driven by pluggable analysis */}
      {(analysis?.readoutLabel || analysis?.tieFieldName) && (
        <div className="fb-grid" style={{ "--fb-cols": 2, marginTop: 12 }}>
          {analysis.readoutLabel && (
            <div className="fb-field">
              <span className="fb-label">{analysis.readoutLabel}</span>
              <div className="moe-readout">{analysis.readoutText || "—"}</div>
            </div>
          )}

          {analysis.tieFieldName && (
            <div className="fb-field">
              <label className="fb-label" htmlFor={`fb-tie-${field.name}`}>
                {analysis.tieLabel} <span className="fb-req">*</span>
              </label>
              <select
                id={`fb-tie-${field.name}`}
                className="fb-input fb-select"
                disabled={ctx.readOnly}
                value={ctx.values[analysis.tieFieldName] || ""}
                onChange={(e) => ctx.setMany([[analysis.tieFieldName, e.target.value]])}
              >
                <option value="">-- Select --</option>
                {(analysis.tieOptions || []).map((o) => (
                  <option key={o.value} value={o.value}>
                    {o.label}
                  </option>
                ))}
              </select>
            </div>
          )}
        </div>
      )}

      {analysis?.warningText && (
        <p className="fb-warning" style={{ marginTop: 8 }}>
          {analysis.warningText}
        </p>
      )}

      {error && (
        <p className="fb-error" role="alert">
          {error}
        </p>
      )}
    </div>
  );
}
