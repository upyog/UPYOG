ALTER TABLE egf_contractor ADD COLUMN IF NOT EXISTS msme boolean DEFAULT false;
ALTER TABLE egf_contractor ADD COLUMN IF NOT EXISTS urnnumber varchar(50);
