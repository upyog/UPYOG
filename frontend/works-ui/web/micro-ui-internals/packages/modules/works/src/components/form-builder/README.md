# UPYOG Reusable Form Builder

Schema-driven, module-agnostic form engine and React UI designed for reuse across all UPYOG modules (`Works`, `PT`, `TL`, `OBPS`, etc.).

## Cross-Module Usage

Other UPYOG modules can consume the form builder in either of two ways:

1. **Via Digit Component Registry** (zero coupling between modules):
   ```jsx
   const FormBuilder = Digit.ComponentRegistryService.getComponent("FormBuilder");
   ```
2. **Direct package import**:
   ```jsx
   import { FormBuilder, formEngine, formStorage } from "@nudmcdgnpm/upyog-ui-module-works";
   ```

## Architecture

- **`formEngine.js`** — Pure, framework-agnostic functions: path helpers (`getIn`, `setIn`, `lookup`), conditional logic (`check`, `isVisible`, `isRequired`), date helpers (`shiftIsoDate`, `daysBetween`, `resolveDateBounds`), payload cleaning (`cleanValues`), field-level validation (`validateFields`), computed aggregations (`computeAll`), and error parsing (`extractApiError`).
- **`formStorage.js`** — `Digit.LocalStorage` persistence helpers (`loadPersistedForm`, `savePersistedForm`, `clearPersistedForm`, `serializeForStorage`) that safely strip browser `File`/`Blob` objects while preserving uploaded `fileStoreId` metadata across page refreshes.
- **`FormBuilder.js`** — React UI rendering accordion sections, stepper/quick-jump navigation, responsive grids, file upload controls (`FileControl` / `FileListControl`), auto-calculations (`autoCalcDays`, `autoFillOffset`), and submit/draft lifecycle.
- **`TableRepeat.js`** — Generic editable table renderer for `type: "repeat"` fields with `layout: "table"`, supporting unique-per-row columns (`unique: true`) and pluggable domain hooks (`tableRules`).
- **`useOption.js`** — React Query-backed option loader for static arrays, MDMS masters, and dependent dropdowns (`dependsOn` + `{placeholder}` specs).
- **`UnsavedPrompt.js`** — Route-change prompt when `dirty` is true.
- **Domain rules stay out of the builder** — Cross-field validation and table analysis live in `src/config/*.validate.js` and `src/config/*.tableRules.js`.

---

## Field Types

| `type` | Control | Notes |
|---|---|---|
| `text` | `<input type="text">` | Supports `maxLength`, `pattern`, `format`, `transform`, `placeholder` |
| `textarea` | `<textarea>` | Shows live character counter when `minLength` or `maxLength` is set; supports `rows`, `transform` |
| `integer` | Numeric `<input>` (`\d*`) | Validated against `min` / `max` |
| `decimal` / `percentage` | Decimal input with optional `prefix`/`suffix` | Configurable `decimals` (default `2`); `percentage` defaults to `0..100` and `%` suffix |
| `amount` | INR amount `<input>` (max 2 decimals) | Optional `maxFromField` + `maxBlockMessage` hard cap (`AmountControl`) |
| `phone` | `+91` prefixed 10-digit tel input | Built-in mobile validation; customizable `countryCode` |
| `email` | `<input type="email">` | Auto-lowercases/trims on blur; built-in email validation |
| `select` | `<select>` | Supports static or MDMS/API `options`, `dependsOn`, and `copyMap` |
| `searchableSelect` / `autocomplete` | Filterable combobox dropdown | Live search, clear button, `useOptions`, and `copyMap` |
| `multiselect` | Searchable multi-select with chips | Stores `string[]`; supports `minItems`, `maxItems` |
| `radio` | Radio button group | Same `options` & `copyMap` support as `select` |
| `checkbox` | Checkbox card | Supports `mustBeTrue` for mandatory declarations |
| `checkboxGroup` | Multi-checkbox group | Stores `string[]`; supports `minItems`, `maxItems` |
| `toggle` / `switch` | Accessible boolean toggle switch | Optional `onLabel` / `offLabel` |
| `date` | `<input type="date">` | Supports `minDate`, `maxDate`, `minDateField`, `maxDateField`, `*OffsetDays`, `validateDateBounds` |
| `time` / `datetime` | `<input type="time">` / `datetime-local` | Native time and date-time pickers |
| `dateRange` | From → To date pair | Stores `{ from, to }` |
| `location` / `latLng` | GIS Latitude / Longitude inputs | "Use Current Location" geolocation button + Google Maps link |
| `file` | Single file upload to FileStore | Optional `requireDocName`, `fileTypes`, `maxSizeMB`, built-in **Preview** modal |
| `fileList` | Multi-file upload table | Optional `maxFiles`, `requireDocName`, `fileTypes`, `maxSizeMB`, built-in **Preview** modal |
| `repeat` | Accordion item list or table (`layout: "table"`) | Nestable; supports `min`, `max`, `initialRows`, `defaults`, `itemTitle`, `unique` columns |
| `computed` | Display-only calculated value | `sum`, `diff`, `formula: "qtyUnitPriceGst"`, or `product`; optional `format: "currency"`, `warnIfNotZero` |
| `summaryTable` | Display-only breakdown table | `rows` path expr + `columns` (`field`, `label`, `format`, `percentOf`), `filterKeys`, `emptyMessage` |
| `sectionHeader` / `divider` / `infoBanner` / `keyValue` | Display-only layout blocks | Sub-headings, horizontal rules, tonal banners (`info\|warn\|error\|success`), and read-only context strips |
| Custom | Rendered via `customFields[field.type]` | Registered via `FormBuilder`'s `customFields` prop |

---

## Field Config Keys

### Core & Layout
- `name`, `label`, `type`, `span`, `placeholder`, `default`, `readOnly`
- `visibleWhen`, `required`, `requiredWhen`, `disabledWhen` (all accept condition objects)
- `helpText` — i18n key rendered below the control when no error or warning is present

### Validation & Input Behavior
- `min`, `max` — Numeric bounds (`integer`, `amount`)
- `minLength`, `maxLength` — String length bounds (`text`, `textarea`)
- `pattern`, `patternMessage` — Regex validation & custom error key
- `format` — Built-in format validator for `text`/`textarea`: `"email" | "mobile" | "pan" | "gstin" | "ifsc" | "pincode"`
- `validator` — Name of a function in the `validators` prop: `(value, values, field) => errorMessage | undefined`
- `transform` — Input normalization on change for `text`/`textarea`: `"uppercase" | "lowercase" | "trim"`
- `mustBeTrue` — Checkbox must be `true`

### Dates & Auto-Calculation
- `minDate`, `maxDate` — ISO `"YYYY-MM-DD"` or `"today"` (IST)
- `minDateField`, `minDateOffsetDays`, `maxDateField`, `maxDateOffsetDays` — Dynamic date bounds relative to another field
- `validateDateBounds` — Set `true` to also validate `minDate` / `minDateField` / `maxDateField` on submit in `validateFields`
- `autoCalcDays: { from, to }` — Automatically computes positive day difference between two date fields
- `autoFillOffset: { from, add }` — Auto-fills an editable numeric field when `from` changes

### Options, Files & Computed
- `options`, `dependsOn` — Static array `[{ value, label, parent?, disabled? }]` or `{ source: "mdms" | "api", ... }`
- `fileTypes`, `maxSizeMB`, `maxFiles`, `requireDocName` (defaults `true`; set `false` to skip Document Name input)
- `sum` (`"projects[].components[].amt"`), `diff` (`["a", "b"]`), `formula` (`"qtyUnitPriceGst"`), `product` (`["qty", "rate"]`)

---

## Condition Operators (`check()`)

Used in `visibleWhen`, `requiredWhen`, `disabledWhen`, and section `nextReadyWhen`:

- Logical combinators: `{ all: [...] }`, `{ any: [...] }`, `{ not: <cond> }`
- Equality & membership: `equals`, `notEquals`, `in: [...]`, `notIn: [...]`
- State checks: `truthy: true|false`, `empty: true|false`
- Comparisons: `gtField: "<field>"` (requires other > 0), `gt`, `gte`, `lt`, `lte`, `matches: "<regex>"`

---

## `FormBuilder` Props

| Prop | Default | Description |
|---|---|---|
| `config` | — | Form JSON schema (`{ title, sections, submitLabel? }`) |
| `initialValues` | — | Initial values merged over schema defaults |
| `loadOptions` | — | Async loader `(spec, values) => Promise<Option[]>` |
| `validate` | — | Cross-field validator `(cleanValues, { hasFieldErrors, t }) => { errors, warnings }` |
| `onSubmit` | — | Async submit handler `(cleanValues) => Promise<void>` |
| `onSaveDraft` | — | Optional draft save handler `(cleanValues) => Promise<void>` |
| `onCancel` | — | Optional cancel callback |
| `onDirtyChange` | — | Callback `(dirty: boolean) => void` |
| `onValuesChange` | — | Callback `(values) => void` fired on changes after initial mount |
| `tableRules` | `{}` | Map of repeat field `name` → table rules (`analyze`, `onCellChange`, `hint`) |
| `customFields` | `{}` | Map of custom `field.type` → React component `(props) => JSX` |
| `validators` | `{}` | Map of `field.validator` name → `(value, values, field) => string \| undefined` |
| `initialOpenSections` | `"first"` | `"first"`, `"all"`, or array of section `id`s |
| `layout` | `"accordion"` | `"accordion"` (all sections expandable) or `"wizard"` (step-by-step with per-step validation) |
| `validateOnBlur` | `false` | Validate individual fields inline when they lose focus |
| `showHeader` | `true` | Toggle hero header (title, subtitle, Expand/Collapse All) |
| `showStepper` | `true` | Toggle section stepper bar |
| `apiRef` | — | Imperative ref exposing form methods |
| `uploadModule` | `config.moduleCode \|\| "WORKS"` | Module code sent to `Digit.UploadServices.Filestorage` |
| `onUploadFile` | — | Optional custom async uploader `(rawFile, field) => Promise<{ fileStoreId, ... }>` |
| `persistKey` | — | Key for `Digit.LocalStorage` persistence (survives page refresh; auto-clears on submit, cancel, reset, or navigating to another page) |
| `persistTtl` | `86400` | TTL in seconds for persisted form data in `Digit.LocalStorage` |
| `readOnly` | `false` | Locks all controls and hides action bar |
| `t`, `messages` | — | i18next `t` function and key→English fallback map |

---

## `apiRef` Methods

```js
const formApi = useRef(null);
// formApi.current exposes:
// - getValues()      -> current raw form state
// - getCleanValues() -> E.cleanValues(config, values)
// - setValues(pairs) -> update multiple paths: [[path, val], ...]
// - validate()       -> runs field-level validateFields (returns errors map)
// - submit()         -> triggers full validation + onSubmit
// - clearPersisted() -> clears saved data from Digit.LocalStorage
// - reset()          -> clears storage, restores initial values, and clears errors/warnings/dirty
```

---

## Example: `customFields` & `validators`

```jsx
const GpsPicker = ({ id, value, onChange, disabled }) => (
  <input id={id} className="fb-input" disabled={disabled} value={value ?? ""} onChange={(e) => onChange(e.target.value)} />
);

const validators = {
  evenNumber: (val) => (Number(val) % 2 !== 0 ? "Must be an even number" : undefined),
};

<FormBuilder
  config={formConfig}
  customFields={{ gps: GpsPicker }}
  validators={validators}
  onSubmit={handleSubmit}
/>
```
