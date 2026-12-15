import { toPaise, fromPaise, todayInIndia, normalizeName } from "../components/form-builder/formEngine";

/**
 * Placeholder for a backend uniqueness check.
 * Once a dedicated API exists, this can call the server to verify
 * whether a Project ID is already registered in the database.
 */
// TODO(integration): replace with a real API call that checks whether the Project ID is already registered
async function projectIdExists(projectId) {
    return false;
}

/**
 * Cross-field & business-rule validator for the Create Action Plan form.
 *
 * When does FormBuilder call this?
 * - On Submit, AFTER Layer 1 validation (required fields, regex patterns, min/max)
 *   from `actionPlan.form.json` has already run.
 *
 * Parameters:
 * - `values`: Cleaned form data (any hidden/invisible fields have already been stripped out).
 * - `hasFieldErrors`: Boolean telling us if Layer 1 already found basic field errors.
 * - `t`: Translation function that converts error keys (like "WORKS_AP_ERR_DATE_ORDER")
 *        into localized messages and fills in `{placeholders}` like `{total}` or `{approved}`.
 *
 * Returns:
 * - `{ errors, warnings }`: Two plain objects mapping a dotted field path
 *   (e.g. `"projects.0.components.1.componentAmount"`) to a human-readable message.
 *   - `errors` BLOCK form submission and highlight the exact field in red.
 *   - `warnings` DO NOT block submission; they only show an amber advisory note.
 */
export async function validateActionPlan(values, { hasFieldErrors, t }) {
    console.log("validation called", values, hasFieldErrors);
    const errors = {};
    const warnings = {};

    // Tracks Project IDs already seen inside this Action Plan to catch duplicates
    const seenIds = new Set();

    // Running sum of every component's amount across ALL projects (stored in paise to avoid JS decimal bugs like 0.1 + 0.2 !== 0.3)
    let totalComponents = 0;

    // ── Loop 1: Validate each Project in the Action Plan ──
    (values.projects ?? []).forEach((project, i) => {
        // Rule 1: No duplicate Project IDs within the same Action Plan (case-insensitive)
        const id = (project.projectId ?? "").toUpperCase();
        if (id && seenIds.has(id)) errors[`projects.${i}.projectId`] = t("WORKS_AP_ERR_PROJECT_ID_REPEATED");
        seenIds.add(id);

        // Rule 2: Project Start Date (`from`) cannot be later than End Date (`to`)
        const { from, to } = project.timeRange ?? {};
        if (from && to && from > to) errors[`projects.${i}.timeRange`] = t("WORKS_AP_ERR_DATE_ORDER");

        // Rule 3 (Warning only): If user typed "3" in Declared Component Count but only added 2 components, show a friendly heads-up
        const declared = Number(project.declaredComponentCount);
        const actual = (project.components ?? []).length;
        if (declared && declared !== actual)
            warnings[`projects.${i}.declaredComponentCount`] = t("WORKS_AP_WARN_COMPONENT_COUNT", { declared, actual });

        // Tracks normalized component names inside THIS project to warn about near-duplicates (e.g. "Road Work" vs "road  work")
        const seenNames = new Set();

        // ── Loop 2: Validate each Component inside this Project ──
        (project.components ?? []).forEach((c, j) => {
            // Dotted path pointing FormBuilder to the exact nested component (e.g. "projects.0.components.1")
            const at = `projects.${i}.components.${j}`;

            const entered = c.componentAmount !== undefined && c.componentAmount !== "";

            // Convert rupees -> integer paise (₹100.50 -> 10050) for exact financial math
            const amount = toPaise(c.componentAmount) || 0;
            // Hidden funding fields (e.g. grantAmount when fundSource is OSR) are already stripped by cleanValues()
            const funded = (toPaise(c.grantAmount) || 0) + (toPaise(c.osrAmount) || 0);
            totalComponents += amount;

            // Rule 4: Component amount must be strictly greater than ₹0
            if (entered && amount === 0) errors[`${at}.componentAmount`] = t("WORKS_AP_ERR_AMOUNT_ZERO");

            // Rule 5: Grant + OSR funding must add up to the exact Component Approved Amount
            if (amount && funded !== amount)
                errors[`${at}.componentAmount`] = t("WORKS_AP_ERR_FUNDING_MISMATCH", {
                    funded: fromPaise(funded),
                    amount: fromPaise(amount),
                });

            // Rule 6: If Fund Source is "PARTIAL" (split between Grant & OSR), BOTH amounts must be entered
            if (c.fundSource === "PARTIAL" && (!c.grantAmount || !c.osrAmount))
                errors[`${at}.fundSource`] = t("WORKS_AP_ERR_PARTIAL_BOTH");

            // Rule 7 (Warning only): Flag similar component names within the same project without blocking submission
            const key = normalizeName(c.componentName);
            if (key && seenNames.has(key)) warnings[`${at}.componentName`] = t("WORKS_AP_WARN_SIMILAR_NAME");
            seenNames.add(key);
        });
    });

    // ── Plan-Level Checks (across the entire Action Plan) ──

    // Rule 8: Overall Approved Amount must be > ₹0 AND must exactly equal the sum of all components across all projects
    const enteredApproved = values.approvedAmount !== undefined && values.approvedAmount !== "";
    const approved = toPaise(values.approvedAmount) || 0;
    if (enteredApproved && approved === 0) errors.approvedAmount = t("WORKS_AP_ERR_AMOUNT_ZERO");
    else if (approved && totalComponents !== approved)
        errors.approvedAmount = t("WORKS_AP_ERR_TOTAL_MISMATCH", {
            total: fromPaise(totalComponents),
            approved: fromPaise(approved),
            unallocated: fromPaise(approved - totalComponents),
        });

    // Rule 9: Offline Approval Date cannot be in the future (compared against current IST date)
    if (values.approvalDate && values.approvalDate > todayInIndia())
        errors.approvalDate = t("WORKS_AP_ERR_APPROVAL_FUTURE");

    // Rule 10 (Async Server Check): Runs ONLY if all local field & business checks passed, to avoid unnecessary API calls
    if (!hasFieldErrors && Object.keys(errors).length === 0) {
        await Promise.all(
            (values.projects ?? []).map(async (p, i) => {
                if (await projectIdExists(p.projectId)) errors[`projects.${i}.projectId`] = t("WORKS_AP_ERR_PROJECT_ID_EXISTS");
            })
        );
    }

    return { errors, warnings };
}
