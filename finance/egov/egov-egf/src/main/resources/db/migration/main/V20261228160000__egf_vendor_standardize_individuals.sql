-- Standardize entity type value to INDIVIDUALS across Contractor and Supplier tables.
UPDATE egf_contractor
   SET contractortype = 'INDIVIDUALS'
 WHERE contractortype = 'INDIVIDUAL';

UPDATE egf_supplier
   SET suppliertype = 'INDIVIDUALS'
 WHERE suppliertype = 'INDIVIDUAL';
