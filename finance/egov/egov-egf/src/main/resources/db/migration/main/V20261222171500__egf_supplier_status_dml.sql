INSERT INTO egw_status (ID, MODULETYPE, DESCRIPTION, LASTMODIFIEDDATE, CODE, ORDER_ID)
SELECT nextval('seq_egw_status'), 'Supplier', 'Blacklisted', now(), 'Blacklisted', 3
WHERE NOT EXISTS (SELECT 1 FROM egw_status WHERE moduletype = 'Supplier' AND code = 'Blacklisted');

INSERT INTO egw_status (ID, MODULETYPE, DESCRIPTION, LASTMODIFIEDDATE, CODE, ORDER_ID)
SELECT nextval('seq_egw_status'), 'Supplier', 'Debarred', now(), 'Debarred', 4
WHERE NOT EXISTS (SELECT 1 FROM egw_status WHERE moduletype = 'Supplier' AND code = 'Debarred');
