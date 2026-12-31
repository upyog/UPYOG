INSERT INTO egw_status (ID, MODULETYPE, DESCRIPTION, LASTMODIFIEDDATE, CODE, ORDER_ID)
SELECT nextval('seq_egw_status'), 'Supplier', 'Blacklisted/Debarred', now(), 'Blacklisted/Debarred', 3
WHERE NOT EXISTS (SELECT 1 FROM egw_status WHERE moduletype = 'Supplier' AND code = 'Blacklisted/Debarred');

UPDATE egf_supplier
SET status = (SELECT id FROM egw_status WHERE moduletype = 'Supplier' AND code = 'Blacklisted/Debarred' LIMIT 1)
WHERE status IN (SELECT id FROM egw_status WHERE moduletype = 'Supplier' AND code IN ('Blacklisted', 'Debarred'));

DELETE FROM egw_status
WHERE moduletype = 'Supplier'
  AND code IN ('Blacklisted', 'Debarred');

INSERT INTO egw_status (ID, MODULETYPE, DESCRIPTION, LASTMODIFIEDDATE, CODE, ORDER_ID)
SELECT nextval('seq_egw_status'), 'Contractor', 'Blacklisted/Debarred', now(), 'Blacklisted/Debarred', 3
WHERE NOT EXISTS (SELECT 1 FROM egw_status WHERE moduletype = 'Contractor' AND code = 'Blacklisted/Debarred');

UPDATE egf_contractor
SET status = (SELECT id FROM egw_status WHERE moduletype = 'Contractor' AND code = 'Blacklisted/Debarred' LIMIT 1)
WHERE status IN (SELECT id FROM egw_status WHERE moduletype = 'Contractor' AND code IN ('Blacklisted', 'Debarred'));

DELETE FROM egw_status
WHERE moduletype = 'Contractor'
  AND code IN ('Blacklisted', 'Debarred');
