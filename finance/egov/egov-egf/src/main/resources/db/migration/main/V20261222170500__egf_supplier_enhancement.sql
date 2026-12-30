ALTER TABLE egf_supplier ADD COLUMN IF NOT EXISTS corr_addressline1 varchar(250);
ALTER TABLE egf_supplier ADD COLUMN IF NOT EXISTS corr_addressline2 varchar(250);
ALTER TABLE egf_supplier ADD COLUMN IF NOT EXISTS corr_city varchar(100);
ALTER TABLE egf_supplier ADD COLUMN IF NOT EXISTS corr_state varchar(100);
ALTER TABLE egf_supplier ADD COLUMN IF NOT EXISTS corr_pincode varchar(10);

ALTER TABLE egf_supplier ADD COLUMN IF NOT EXISTS perm_addressline1 varchar(250);
ALTER TABLE egf_supplier ADD COLUMN IF NOT EXISTS perm_addressline2 varchar(250);
ALTER TABLE egf_supplier ADD COLUMN IF NOT EXISTS perm_city varchar(100);
ALTER TABLE egf_supplier ADD COLUMN IF NOT EXISTS perm_state varchar(100);
ALTER TABLE egf_supplier ADD COLUMN IF NOT EXISTS perm_pincode varchar(10);

ALTER TABLE egf_supplier ADD COLUMN IF NOT EXISTS sameascorrespondence boolean DEFAULT false;
ALTER TABLE egf_supplier ADD COLUMN IF NOT EXISTS faxnumber varchar(25);
ALTER TABLE egf_supplier ADD COLUMN IF NOT EXISTS websiteurl varchar(255);
ALTER TABLE egf_supplier ADD COLUMN IF NOT EXISTS msme boolean DEFAULT false;
ALTER TABLE egf_supplier ADD COLUMN IF NOT EXISTS urnnumber varchar(50);
ALTER TABLE egf_supplier ADD COLUMN IF NOT EXISTS previousname varchar(100);
ALTER TABLE egf_supplier ADD COLUMN IF NOT EXISTS blacklistreason varchar(500);
ALTER TABLE egf_supplier ADD COLUMN IF NOT EXISTS orderreference varchar(100);
