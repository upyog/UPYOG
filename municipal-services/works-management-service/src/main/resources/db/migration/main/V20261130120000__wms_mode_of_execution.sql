-- =====================================================================
-- UPYOG Works Management Service (WMS) - Phase 2 : Mode of Execution
-- Flyway migration : src/main/resources/db/migration/main/
-- Conventions (DIGIT):
--   * id           -> UUID as VARCHAR(64)
--   * dates/times  -> BIGINT epoch milliseconds
--   * money        -> NUMERIC(15,2)
--   * master codes -> MDMS codes only
-- No workflow (status column dropped by design); edits allowed via _update.
-- Files        : filestoreId references only (egov-filestore)
-- =====================================================================


-- ---------------------------------------------------------------------
-- 1. MODE OF EXECUTION (header + flat GeM detail columns)
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS eg_wms_mode_of_execution (
    id                              VARCHAR(64)   NOT NULL,
    tenantid                        VARCHAR(64)   NOT NULL,

    applicationnumber               VARCHAR(64)   NOT NULL,        -- idgen, unique
    actionplanid                    VARCHAR(64)   NOT NULL,
    actionplannumber                VARCHAR(64)   NOT NULL,        -- stable across AP versions
    projectid                       VARCHAR(12)   NOT NULL,
    componentid                     VARCHAR(64)   NOT NULL,
    componentnumber                 VARCHAR(64)   NOT NULL,        -- FK to Component.componentNumber
    financialyear                   VARCHAR(16)   NOT NULL,
    scheme                          VARCHAR(64),

    modeofexecution                 VARCHAR(32)   NOT NULL,        -- KPPP / GEM / QUOTATION / DIRECT_ENTRUSTMENT / MANUAL_TENDER
    justification                   TEXT          NOT NULL,
    executionofficer                VARCHAR(256)  NOT NULL,
    remarks                         TEXT          NOT NULL,
    declarationaccepted             BOOLEAN       NOT NULL DEFAULT FALSE,

    -- GeM flat columns (populated only when modeofexecution = GEM)
    procurementtype                 VARCHAR(16),                   -- DP / L1 / BID
    estimatedvalue                  NUMERIC(15,2),

    -- item block (DP, L1)
    gemcategory                     VARCHAR(16),                   -- Goods / Service
    productcategory                 VARCHAR(128),
    subcategory                     VARCHAR(128),
    itemdescription                 TEXT,
    quantity                        NUMERIC(15,2),
    unit                            VARCHAR(32),
    unitprice                       NUMERIC(15,2),
    gstpercent                      NUMERIC(5,2),
    totalvalue                      NUMERIC(15,2),

    -- order block (DP, L1)
    gemarptsref                     VARCHAR(64),
    gemordernumber                  VARCHAR(32),                   -- 10-30 alphanumeric, unique (partial idx below)
    orderdate                       BIGINT,
    consigneedetails                TEXT,
    deliverydate                    BIGINT,                        -- DP
    amountpaid                      NUMERIC(15,2),                 -- DP

    -- bid block
    bidtype                         VARCHAR(16),                   -- Custom / Bunch
    gembidnumber                    VARCHAR(64),
    scopeofwork                     TEXT,
    bidpublishdate                  BIGINT,
    bidenddate                      BIGINT,
    bidopeningdate                  BIGINT,
    prebidmeetingdate               BIGINT,
    bidvaliditydays                 INTEGER,
    emdapplicable                   VARCHAR(8),                    -- Yes / No
    emdamount                       NUMERIC(15,2),

    -- bid award
    gemcontractnumber               VARCHAR(64),
    awarddate                       BIGINT,
    awardedvalue                    NUMERIC(15,2),
    contractperioddays              INTEGER,

    -- performance security
    performancesecurityamount       NUMERIC(15,2),
    performancesecurityvaliditydays INTEGER,
    performancesecurityinstrument   VARCHAR(64),

    -- justifications
    fewbidsjustification            TEXT,
    tiebreakremark                  TEXT,
    l1justification                 TEXT,

    isactive                        BOOLEAN       NOT NULL DEFAULT TRUE,
    additionaldetails               JSONB,
    createdby                       VARCHAR(64)   NOT NULL,
    createdtime                     BIGINT        NOT NULL,
    lastmodifiedby                  VARCHAR(64),
    lastmodifiedtime                BIGINT,

    CONSTRAINT pk_eg_wms_moe PRIMARY KEY (id),
    CONSTRAINT uk_eg_wms_moe_appno UNIQUE (applicationnumber),
    CONSTRAINT chk_eg_wms_moe_est_amount CHECK (estimatedvalue IS NULL OR estimatedvalue >= 0),
    CONSTRAINT chk_eg_wms_moe_total     CHECK (totalvalue    IS NULL OR totalvalue    >= 0),
    CONSTRAINT chk_eg_wms_moe_awarded   CHECK (awardedvalue  IS NULL OR awardedvalue  >= 0),
    CONSTRAINT chk_eg_wms_moe_amtpaid   CHECK (amountpaid    IS NULL OR amountpaid    >= 0)
);

-- FR-GEM-01: one active MoE per component (business key, DB-enforced)
CREATE UNIQUE INDEX IF NOT EXISTS uk_eg_wms_moe_component_active
    ON eg_wms_mode_of_execution (tenantid, componentnumber) WHERE isactive = TRUE;

-- FR-DP-03 / FR-L1-04: GeM order number uniqueness (case-insensitive)
CREATE UNIQUE INDEX IF NOT EXISTS uk_eg_wms_moe_ordernumber
    ON eg_wms_mode_of_execution (UPPER(gemordernumber))
    WHERE gemordernumber IS NOT NULL AND isactive = TRUE;

CREATE INDEX IF NOT EXISTS idx_eg_wms_moe_tenant_mode  ON eg_wms_mode_of_execution (tenantid, modeofexecution);
CREATE INDEX IF NOT EXISTS idx_eg_wms_moe_apnumber     ON eg_wms_mode_of_execution (tenantid, actionplannumber);
CREATE INDEX IF NOT EXISTS idx_eg_wms_moe_projectid    ON eg_wms_mode_of_execution (tenantid, projectid);
CREATE INDEX IF NOT EXISTS idx_eg_wms_moe_compnumber   ON eg_wms_mode_of_execution (tenantid, componentnumber);
CREATE INDEX IF NOT EXISTS idx_eg_wms_moe_createdtime  ON eg_wms_mode_of_execution (createdtime DESC);


-- ---------------------------------------------------------------------
-- 2. SELLER - unified: compared sellers (L1) + bidders (BID) + selected vendor
--    Discriminated by (seller_role, is_selected).
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS eg_wms_moe_seller (
    id                      VARCHAR(64)   NOT NULL,
    tenantid                VARCHAR(64)   NOT NULL,
    moeid                   VARCHAR(64)   NOT NULL,

    sellerrole              VARCHAR(16)   NOT NULL,                -- COMPARED / BIDDER / SELECTED
    isselected              BOOLEAN       NOT NULL DEFAULT FALSE,  -- true only for the final chosen vendor

    sellername              VARCHAR(256)  NOT NULL,
    make                    VARCHAR(256),                          -- COMPARED (L1)
    unit                    VARCHAR(32),                           -- COMPARED (L1)
    unitprice               NUMERIC(15,2),                         -- COMPARED (L1)

    gemsellerid             VARCHAR(64),
    technicalstatus         VARCHAR(16),                           -- BIDDER: Qualified / Disqualified
    disqualificationreason  TEXT,                                  -- BIDDER
    quotedprice             NUMERIC(15,2),                         -- BIDDER

    -- SELECTED vendor details
    gstin                   VARCHAR(15),
    pan                     VARCHAR(10),
    mobile                  VARCHAR(16),
    email                   VARCHAR(128),
    vendoraddress           TEXT,

    isactive                BOOLEAN       NOT NULL DEFAULT TRUE,
    additionaldetails       JSONB,
    createdby               VARCHAR(64)   NOT NULL,
    createdtime             BIGINT        NOT NULL,
    lastmodifiedby          VARCHAR(64),
    lastmodifiedtime        BIGINT,

    CONSTRAINT pk_eg_wms_moe_seller PRIMARY KEY (id),
    CONSTRAINT fk_eg_wms_moe_seller_moe FOREIGN KEY (moeid) REFERENCES eg_wms_mode_of_execution (id),
    CONSTRAINT chk_eg_wms_moe_seller_role CHECK (sellerrole IN ('COMPARED', 'BIDDER', 'SELECTED'))
);

-- Exactly one selected seller per MoE
CREATE UNIQUE INDEX IF NOT EXISTS uk_eg_wms_moe_seller_selected
    ON eg_wms_moe_seller (moeid)
    WHERE isselected = TRUE AND isactive = TRUE;

CREATE INDEX IF NOT EXISTS idx_eg_wms_moe_seller_moe_role ON eg_wms_moe_seller (moeid, sellerrole);
CREATE INDEX IF NOT EXISTS idx_eg_wms_moe_seller_gemid   ON eg_wms_moe_seller (tenantid, gemsellerid);
CREATE INDEX IF NOT EXISTS idx_eg_wms_moe_seller_gstin   ON eg_wms_moe_seller (tenantid, UPPER(gstin));


-- ---------------------------------------------------------------------
-- 3. DOCUMENT - one row per uploaded PDF (filestoreId reference)
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS eg_wms_moe_document (
    id                      VARCHAR(64)   NOT NULL,
    tenantid                VARCHAR(64)   NOT NULL,
    moeid                   VARCHAR(64)   NOT NULL,

    documenttype            VARCHAR(64)   NOT NULL,                -- MDMS DocumentTypeMaster code
    filestoreid             VARCHAR(64)   NOT NULL,
    filename                VARCHAR(256),

    isactive                BOOLEAN       NOT NULL DEFAULT TRUE,
    createdby               VARCHAR(64)   NOT NULL,
    createdtime             BIGINT        NOT NULL,
    lastmodifiedby          VARCHAR(64),
    lastmodifiedtime        BIGINT,

    CONSTRAINT pk_eg_wms_moe_document PRIMARY KEY (id),
    CONSTRAINT fk_eg_wms_moe_doc_moe FOREIGN KEY (moeid) REFERENCES eg_wms_mode_of_execution (id)
);

CREATE INDEX IF NOT EXISTS idx_eg_wms_moe_doc_moe_type ON eg_wms_moe_document (moeid, documenttype);
CREATE INDEX IF NOT EXISTS idx_eg_wms_moe_doc_fs      ON eg_wms_moe_document (tenantid, filestoreid);


-- ---------------------------------------------------------------------
-- Audit shadow tables (persister writes pre-change snapshots)
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS eg_wms_mode_of_execution_audit (LIKE eg_wms_mode_of_execution INCLUDING DEFAULTS);
CREATE TABLE IF NOT EXISTS eg_wms_moe_seller_audit        (LIKE eg_wms_moe_seller        INCLUDING DEFAULTS);
CREATE TABLE IF NOT EXISTS eg_wms_moe_document_audit      (LIKE eg_wms_moe_document      INCLUDING DEFAULTS);

CREATE INDEX IF NOT EXISTS idx_eg_wms_moe_audit_id        ON eg_wms_mode_of_execution_audit (id);
CREATE INDEX IF NOT EXISTS idx_eg_wms_moe_seller_audit_id ON eg_wms_moe_seller_audit        (id);
CREATE INDEX IF NOT EXISTS idx_eg_wms_moe_doc_audit_id    ON eg_wms_moe_document_audit      (id);


-- ---------------------------------------------------------------------
-- Idgen sequence for the MoE application number
-- ---------------------------------------------------------------------
CREATE SEQUENCE IF NOT EXISTS seq_eg_wms_moe_application;
