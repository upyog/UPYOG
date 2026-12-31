-- Track whether a Contractor or Supplier record originated from Finance UI or Works REST API.
ALTER TABLE egf_contractor
    ADD COLUMN IF NOT EXISTS created_source character varying(20) NOT NULL DEFAULT 'FINANCE';

ALTER TABLE egf_supplier
    ADD COLUMN IF NOT EXISTS created_source character varying(20) NOT NULL DEFAULT 'FINANCE';

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint
        WHERE conname = 'chk_egf_contractor_created_source'
          AND conrelid = 'egf_contractor'::regclass
    ) THEN
        ALTER TABLE egf_contractor
            ADD CONSTRAINT chk_egf_contractor_created_source
            CHECK (created_source IN ('FINANCE', 'WORKS'));
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint
        WHERE conname = 'chk_egf_supplier_created_source'
          AND conrelid = 'egf_supplier'::regclass
    ) THEN
        ALTER TABLE egf_supplier
            ADD CONSTRAINT chk_egf_supplier_created_source
            CHECK (created_source IN ('FINANCE', 'WORKS'));
    END IF;
END $$;
