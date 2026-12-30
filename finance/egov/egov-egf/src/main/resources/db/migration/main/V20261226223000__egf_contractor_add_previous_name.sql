-- Add previousname column to egf_contractor to match egf_supplier behavior
ALTER TABLE egf_contractor
    ADD COLUMN IF NOT EXISTS previousname character varying(100);
