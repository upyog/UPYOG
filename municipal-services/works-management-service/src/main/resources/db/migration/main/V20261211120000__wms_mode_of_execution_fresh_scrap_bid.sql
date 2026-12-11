-- =====================================================================
-- UPYOG Works Management Service (WMS) - Mode of Execution
-- Required Changes #8 : BID = Fresh Bid or Scrap Bid selection
--   isfreshbid         : YES  -> continues on the existing Fresh Bid form
--                        NO   -> captures the Scrap Bid fields below
--   extensionrenewal   : only meaningful when isfreshbid = FALSE
--   extendedperioddays : mandatory only when extensionrenewal = TRUE
--   scrapbidjustification : mandatory on the Scrap Bid flow
--
-- Scrap Bid supporting documents reuse eg_wms_moe_document with a new
-- MDMS DocumentType code (e.g. SCRAP_BID_SUPPORTING); no DB change needed.
-- =====================================================================

ALTER TABLE eg_wms_mode_of_execution
    ADD COLUMN IF NOT EXISTS isfreshbid            BOOLEAN,
    ADD COLUMN IF NOT EXISTS extensionrenewal      BOOLEAN,
    ADD COLUMN IF NOT EXISTS extendedperioddays    INTEGER,
    ADD COLUMN IF NOT EXISTS scrapbidjustification TEXT;
    ADD COLUMN IF NOT EXISTS overagejustification TEXT;

ALTER TABLE eg_wms_mode_of_execution
DROP CONSTRAINT IF EXISTS chk_eg_wms_moe_extended_period;
ALTER TABLE eg_wms_mode_of_execution
    ADD  CONSTRAINT chk_eg_wms_moe_extended_period
        CHECK (
            extendedperioddays IS NULL
                OR (extensionrenewal = TRUE AND extendedperioddays > 0)
            );

-- Audit shadow was created with LIKE ... INCLUDING DEFAULTS; propagate the
-- new columns so the persister can snapshot them on every update.
ALTER TABLE eg_wms_mode_of_execution_audit
    ADD COLUMN IF NOT EXISTS isfreshbid            BOOLEAN,
    ADD COLUMN IF NOT EXISTS extensionrenewal      BOOLEAN,
    ADD COLUMN IF NOT EXISTS extendedperioddays    INTEGER,
    ADD COLUMN IF NOT EXISTS scrapbidjustification TEXT;
    ADD COLUMN IF NOT EXISTS overagejustification TEXT;



