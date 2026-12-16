const fmtINR = (x) =>
  `₹${Number(x || 0).toLocaleString("en-IN", { maximumFractionDigits: 2 })}`;

/**
 * Domain-specific table rules for Mode of Execution (`sellersCompared` & `bidders`).
 * Passed into <FormBuilder tableRules={modeOfExecutionTableRules} /> so
 * components/form-builder/TableRepeat.js stays 100% generic and reusable.
 */
export const modeOfExecutionTableRules = {
  sellersCompared: {
    showFlagsColumn: true,
    hint: ({ field }) =>
      `Minimum ${field.minSellers || 3} sellers of different credentials from the Contractor / Supplier Master. Same Make/OEM and duplicate sellers are flagged automatically.`,

    analyze: (items, ctx, colOptions) => {
      const contractorOptions = colOptions.sellerName || [];
      const minSellers = 3;
      const rows = items.map((r, idx) => ({
        idx,
        name: String(r?.sellerName || "").trim(),
        make: String(r?.makeOem || "").trim().toLowerCase(),
        unit: String(r?.unit || "").trim(),
        price: parseFloat(r?.unitPrice) || 0,
      }));
      const valid = rows.filter((x) => x.name && x.price > 0);
      const nameCounts = {};
      const makeCounts = {};
      valid.forEach((x) => {
        nameCounts[x.name] = (nameCounts[x.name] || 0) + 1;
        if (x.make) makeCounts[x.make] = (makeCounts[x.make] || 0) + 1;
      });

      let tied = [];
      let l1Row = null;
      const tieSelected = ctx.values.l1TieSelectedSeller || "";

      if (valid.length > 0) {
        const minPrice = Math.min(...valid.map((x) => x.price));
        tied = valid.filter((x) => x.price === minPrice);
        l1Row =
          tied.length > 1
            ? tied.find((x) => x.name === tieSelected) || null
            : tied[0];
      }

      const rowFlags = rows.map((x) => {
        const flags = [];
        if (l1Row && l1Row.idx === x.idx) flags.push({ label: "L1", cls: "moe-flag--l1" });
        if (tied.length > 1 && tied.some((t) => t.idx === x.idx)) {
          flags.push({ label: "Tie – equal lowest", cls: "moe-flag--warn" });
        }
        if (x.name && nameCounts[x.name] > 1) {
          flags.push({ label: "Duplicate seller", cls: "moe-flag--err" });
        }
        if (x.make && x.name && x.price > 0 && makeCounts[x.make] > 1) {
          flags.push({ label: "Same make", cls: "moe-flag--warn" });
        }
        return flags;
      });

      const l1Opt = l1Row
        ? contractorOptions.find((c) => c.value === l1Row.name || c.label === l1Row.name)
        : null;
      const l1DisplayName = l1Opt?.label || l1Row?.name || "";

      // Compute auto-sync pairs for unitPrice + Selected Seller details + tie state
      const hasTie = tied.length > 1;
      const syncUpdates = [];
      if (Boolean(ctx.values.l1HasTie) !== hasTie) {
        syncUpdates.push(["l1HasTie", hasTie]);
        if (!hasTie && ctx.values.tieBreakRemark) {
          syncUpdates.push(["tieBreakRemark", ""]);
        }
      }
      if (l1Row) {
        if (String(ctx.values.unitPrice || "") !== String(l1Row.price)) {
          syncUpdates.push(["unitPrice", String(l1Row.price)]);
        }
        if (ctx.values.sellerName !== l1Row.name) {
          syncUpdates.push(["sellerName", l1Row.name]);
          if (l1Opt?.gemSellerId) syncUpdates.push(["sellerGemId", l1Opt.gemSellerId]);
          if (l1Opt?.gstin) syncUpdates.push(["sellerGstin", l1Opt.gstin]);
          if (l1Opt?.address || l1Opt?.vendorAddress) {
            syncUpdates.push(["sellerAddress", l1Opt.address || l1Opt.vendorAddress]);
          }
        }
      }

      return {
        rowFlags,
        highlightRowIndex: l1Row ? l1Row.idx : -1,
        readoutLabel: "L1 Seller (auto – lowest price)",
        readoutText: l1Row
          ? `${l1DisplayName} – ${fmtINR(l1Row.price)}${l1Row.unit ? ` / ${l1Row.unit}` : ""}`
          : hasTie
          ? "Tie – select L1 seller"
          : "—",
        tieFieldName: hasTie ? "l1TieSelectedSeller" : null,
        tieLabel: "Equal lowest price – select L1 seller",
        tieOptions: tied.map((t) => {
          const opt = contractorOptions.find((c) => c.value === t.name || c.label === t.name);
          return { value: t.name, label: opt?.label || t.name };
        }),
        warningText:
          valid.length < minSellers
            ? `Only ${valid.length} valid seller(s) entered; minimum is ${minSellers}. Please provide a justification below.`
            : "",
        syncKey: `${l1Row ? `${l1Row.name}|${l1Row.price}` : ""}|tie:${hasTie}`,
        syncUpdates,
      };
    },
  },

  bidders: {
    showFlagsColumn: true,
    hint: () =>
      "Minimum 1 technically qualified bidder is needed. Fewer than 3 bids need a justification note. The qualified bidder with the lowest price is flagged L1 automatically.",

    onCellChange: (rowIdx, colName, val, _row, _ctx, colOptions, path) => {
      if (colName === "bidderName") {
        const contractorOptions = colOptions.bidderName || [];
        const match = contractorOptions.find((c) => c.label === val || c.value === val);
        if (match?.gemSellerId) {
          return [[`${path}.${rowIdx}.gemSellerId`, match.gemSellerId]];
        }
      }
      if (colName === "technicalStatus" && val === "QUALIFIED") {
        return [[`${path}.${rowIdx}.disqualificationReason`, ""]];
      }
      return [];
    },

    analyze: (items, ctx, colOptions) => {
      const contractorOptions = colOptions.bidderName || [];
      const rows = items.map((r, idx) => ({
        idx,
        name: String(r?.bidderName || "").trim(),
        sid: String(r?.gemSellerId || "").trim(),
        qualified: (r?.technicalStatus || "QUALIFIED") === "QUALIFIED",
        price: parseFloat(r?.quotedPrice) || 0,
      }));
      const valid = rows.filter((x) => x.name && x.price > 0);
      const qualified = valid.filter((x) => x.qualified);
      const l1Row =
        qualified.length > 0
          ? qualified.reduce((a, b) => (b.price < a.price ? b : a))
          : null;

      const rowFlags = rows.map((x) => {
        const flags = [];
        if (l1Row && l1Row.idx === x.idx) flags.push({ label: "L1", cls: "moe-flag--l1" });
        if (!x.qualified && x.name) flags.push({ label: "Disqualified", cls: "moe-flag--err" });
        return flags;
      });

      const syncUpdates = [];
      if (l1Row) {
        const match = contractorOptions.find(
          (c) => c.value === l1Row.name || c.label === l1Row.name
        );
        const targetSellerVal = match ? match.value : l1Row.name;
        if (targetSellerVal && ctx.values.sellerName !== targetSellerVal) {
          syncUpdates.push(["sellerName", targetSellerVal]);
        }
        const gemId = l1Row.sid || match?.gemSellerId || "";
        if (gemId && ctx.values.sellerGemId !== gemId) {
          syncUpdates.push(["sellerGemId", gemId]);
        }
        if (match?.gstin && !ctx.values.sellerGstin) {
          syncUpdates.push(["sellerGstin", match.gstin]);
        }
        if ((match?.address || match?.vendorAddress) && !ctx.values.sellerAddress) {
          syncUpdates.push(["sellerAddress", match.address || match.vendorAddress]);
        }
      }

      return {
        rowFlags,
        highlightRowIndex: l1Row ? l1Row.idx : -1,
        readoutLabel: "L1 Bidder (auto – lowest qualified price)",
        readoutText: l1Row ? `${l1Row.name} – ${fmtINR(l1Row.price)}` : "—",
        warningText:
          valid.length < 3
            ? `Fewer than 3 valid bids entered (${valid.length}). Please provide a justification note below.`
            : "",
        syncKey: l1Row ? `${l1Row.name}|${l1Row.sid}|${l1Row.price}` : "",
        syncUpdates,
      };
    },
  },
};
