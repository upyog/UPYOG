
DROP INDEX IF EXISTS uk_ug_wms_ap_pd_one;

CREATE INDEX IF NOT EXISTS idx_ug_wms_ap_pd_actionplan_active
    ON ug_wms_ap_project_detail (actionplanid)
    WHERE isactive = TRUE;
