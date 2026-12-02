package org.upyog.wms.constants;

/** Validation rule IDs returned as error codes (format of an error key: RULE_ID:fieldPath). */
public final class ErrorCodes {

    private ErrorCodes() {
    }

    public static final String REQUIRED = "WMS_AP_REQUIRED";
    public static final String INVALID_FORMAT = "WMS_AP_INVALID_FORMAT";
    public static final String INVALID_MASTER = "WMS_AP_INVALID_MASTER_VALUE";
    public static final String INVALID_AMOUNT = "WMS_AP_INVALID_AMOUNT";
    public static final String INVALID_DATE = "WMS_AP_INVALID_DATE";
    public static final String COMPONENT_TOTAL_MISMATCH = "WMS_AP_COMPONENT_TOTAL_MISMATCH";
    public static final String COMPONENT_OVER_ALLOCATED = "WMS_AP_COMPONENT_OVER_ALLOCATED";
    public static final String COMPONENT_COUNT_MISMATCH = "WMS_AP_COMPONENT_COUNT_MISMATCH";
    public static final String FUND_TOTAL_MISMATCH = "WMS_AP_FUND_TOTAL_MISMATCH";
    public static final String FUND_SOURCE_CONFLICT = "WMS_AP_FUND_SOURCE_CONFLICT";
    public static final String DUPLICATE = "WMS_AP_DUPLICATE";
    public static final String DOCUMENT_REQUIRED = "WMS_AP_DOCUMENT_REQUIRED";
    public static final String DOCUMENT_LIMIT = "WMS_AP_DOCUMENT_LIMIT_EXCEEDED";
    public static final String DECLARATION_REQUIRED = "WMS_AP_DECLARATION_REQUIRED";
    public static final String INVALID_ACTION = "WMS_AP_INVALID_ACTION";
    public static final String NOT_EDITABLE = "WMS_AP_NOT_EDITABLE";
    public static final String NOT_FOUND = "WMS_AP_NOT_FOUND";
    public static final String UNAUTHORIZED = "WMS_AP_UNAUTHORIZED";
    public static final String MAKER_CHECKER = "WMS_AP_MAKER_CHECKER_VIOLATION";
    public static final String REVISION_NOT_ALLOWED = "WMS_AP_REVISION_NOT_ALLOWED";
    public static final String PROJECT_ALREADY_REGISTERED = "WMS_AP_PROJECT_ALREADY_REGISTERED";
    public static final String INVALID_SEARCH = "WMS_AP_INVALID_SEARCH";
    public static final String CONFIG_MISSING = "WMS_AP_CONFIGURATION_MISSING";
    public static final String EXTERNAL_SERVICE = "WMS_EXTERNAL_SERVICE_ERROR";

    // ---- Mode of Execution (Phase 2) ----
    public static final String MOE_REQUIRED                 = "WMS_MOE_REQUIRED";
    public static final String MOE_INVALID_FORMAT           = "WMS_MOE_INVALID_FORMAT";
    public static final String MOE_INVALID_MASTER           = "WMS_MOE_INVALID_MASTER_VALUE";
    public static final String MOE_INVALID_AMOUNT           = "WMS_MOE_INVALID_AMOUNT";
    public static final String MOE_INVALID_DATE             = "WMS_MOE_INVALID_DATE";
    public static final String MOE_COMPONENT_NOT_ELIGIBLE   = "WMS_MOE_COMPONENT_NOT_ELIGIBLE";
    public static final String MOE_VALUE_EXCEEDS_APPROVED   = "WMS_MOE_VALUE_EXCEEDS_APPROVED";
    public static final String MOE_PROCUREMENT_TYPE_OUT_OF_RANGE = "WMS_MOE_PROCUREMENT_TYPE_OUT_OF_RANGE";
    public static final String MOE_ORDER_NO_DUPLICATE       = "WMS_MOE_ORDER_NUMBER_DUPLICATE";
    public static final String MOE_SELECTED_SELLER_MUST_BE_L1 = "WMS_MOE_SELECTED_SELLER_MUST_BE_L1";
    public static final String MOE_DUPLICATE_SELLER         = "WMS_MOE_DUPLICATE_SELLER";
    public static final String MOE_TIE_REMARK_REQUIRED      = "WMS_MOE_TIE_REMARK_REQUIRED";
    public static final String MOE_FEW_SELLERS_JUSTIFICATION = "WMS_MOE_FEW_SELLERS_JUSTIFICATION_REQUIRED";
    public static final String MOE_FEW_BIDS_JUSTIFICATION   = "WMS_MOE_FEW_BIDS_JUSTIFICATION_REQUIRED";
    public static final String MOE_BID_DATES_INVALID = "WMS_MOE_BID_DATES_INVALID";
    public static final String MOE_EMD_AMOUNT_REQUIRED      = "WMS_MOE_EMD_AMOUNT_REQUIRED";
    public static final String MOE_PERFORMANCE_SECURITY_REQUIRED = "WMS_MOE_PERFORMANCE_SECURITY_REQUIRED";
    public static final String MOE_DOCUMENT_REQUIRED        = "WMS_MOE_DOCUMENT_REQUIRED";
    public static final String MOE_DOCUMENT_LIMIT           = "WMS_MOE_DOCUMENT_LIMIT_EXCEEDED";
    public static final String MOE_DECLARATION_REQUIRED     = "WMS_MOE_DECLARATION_REQUIRED";
    public static final String MOE_NOT_FOUND                = "WMS_MOE_NOT_FOUND";
    public static final String MOE_IMMUTABLE_FIELD          = "WMS_MOE_IMMUTABLE_FIELD";
    public static final String MOE_INVALID_SEARCH           = "WMS_MOE_INVALID_SEARCH";
}
