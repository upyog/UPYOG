package org.upyog.wms.constants;

/** Static scalars used across the Mode of Execution flow. Thresholds come from MDMS; these are fallbacks only. */
public final class MoeConstants {

    private MoeConstants() {
    }

    // MDMS module / master names
    public static final String MDMS_MODULE               = "WorksManagement";
    public static final String MDMS_MASTER_CONFIG        = "ModeOfExecutionConfig";
    public static final String MDMS_MASTER_MODE          = "ModeOfExecutionMaster";
    public static final String MDMS_MASTER_PROC_TYPE     = "ProcurementTypeMaster";
    public static final String MDMS_MASTER_GEM_CATEGORY  = "GemCategoryMaster";
    public static final String MDMS_MASTER_PRODUCT       = "GemProductCategoryMaster";
    public static final String MDMS_MASTER_SUBCATEGORY   = "GemSubCategoryMaster";
    public static final String MDMS_MASTER_UNIT          = "UnitMaster";
    public static final String MDMS_MASTER_GST           = "GstPercentMaster";
    public static final String MDMS_MASTER_BID_TYPE      = "BidTypeMaster";
    public static final String MDMS_MASTER_EMD           = "EmdApplicableMaster";
    public static final String MDMS_MASTER_PS_INSTRUMENT = "PerformanceSecurityInstrumentMaster";
    public static final String MDMS_MASTER_DOC_TYPE      = "DocumentTypeMaster";

    // Threshold fallbacks (defaults from GFR 2017 / PDF §3; MDMS overrides)
    public static final long DEFAULT_DP_LIMIT              = 25_000L;
    public static final long DEFAULT_L1_LIMIT              = 5_00_000L;
    public static final int  DEFAULT_MIN_SELLERS           = 3;
    public static final int  DEFAULT_MIN_BID_DAYS          = 21;
    public static final int  DEFAULT_MAX_DOCS_PER_TYPE     = 5;
    public static final int  DEFAULT_MAX_DOC_MB            = 50;

    // Formats
    public static final String GEM_ORDER_NO_REGEX = "^[A-Za-z0-9]{10,30}$";
    public static final String GSTIN_REGEX        = "^\\d{2}[A-Z]{5}\\d{4}[A-Z][1-9A-Z]Z[0-9A-Z]$";
    public static final String PAN_REGEX          = "^[A-Z]{5}[0-9]{4}[A-Z]$";
    public static final String MOBILE_REGEX       = "^[6-9]\\d{9}$";
    public static final String EMAIL_REGEX        = "^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$";

    // Status values (Component.status) considered eligible
    public static final String COMPONENT_ACTIVE = "ACTIVE";

    // Action Plan status considered eligible for Mode of Execution
    public static final String ACTION_PLAN_APPROVED = "APPROVED";
}
