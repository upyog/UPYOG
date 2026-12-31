-- Workflow columns on egf_contractor and egf_supplier
ALTER TABLE egf_contractor ADD COLUMN IF NOT EXISTS state_id bigint;
ALTER TABLE egf_contractor ADD COLUMN IF NOT EXISTS approval_status varchar(30) DEFAULT 'APPROVED';
ALTER TABLE egf_contractor ADD COLUMN IF NOT EXISTS pending_payload text;

ALTER TABLE egf_supplier ADD COLUMN IF NOT EXISTS state_id bigint;
ALTER TABLE egf_supplier ADD COLUMN IF NOT EXISTS approval_status varchar(30) DEFAULT 'APPROVED';
ALTER TABLE egf_supplier ADD COLUMN IF NOT EXISTS pending_payload text;

-- Ensure existing records are marked APPROVED
UPDATE egf_contractor SET approval_status = 'APPROVED' WHERE approval_status IS NULL;
UPDATE egf_supplier SET approval_status = 'APPROVED' WHERE approval_status IS NULL;

-- Seed Pending Approval status in egw_status for Contractor and Supplier
INSERT INTO egw_status (ID, MODULETYPE, DESCRIPTION, LASTMODIFIEDDATE, CODE, ORDER_ID)
SELECT nextval('seq_egw_status'), 'Contractor', 'Pending Approval', now(), 'Pending Approval', 0
WHERE NOT EXISTS (SELECT 1 FROM egw_status WHERE moduletype = 'Contractor' AND code = 'Pending Approval');

INSERT INTO egw_status (ID, MODULETYPE, DESCRIPTION, LASTMODIFIEDDATE, CODE, ORDER_ID)
SELECT nextval('seq_egw_status'), 'Supplier', 'Pending Approval', now(), 'Pending Approval', 0
WHERE NOT EXISTS (SELECT 1 FROM egw_status WHERE moduletype = 'Supplier' AND code = 'Pending Approval');

-- Register Contractor and Supplier in eg_wf_types for Finance Inbox
INSERT INTO eg_wf_types (id, module, type, link, createdby, createddate, lastmodifiedby, lastmodifieddate, enabled, grouped, typefqn, displayname, version)
SELECT nextval('seq_eg_wf_types'),
       COALESCE((SELECT id FROM eg_module WHERE name = 'EGF' LIMIT 1), 302),
       'Contractor',
       '/services/EGF/contractor/inbox/:ID',
       1, now(), 1, now(), true, false,
       'org.egov.model.masters.Contractor',
       'Contractor Master',
       0
WHERE NOT EXISTS (SELECT 1 FROM eg_wf_types WHERE type = 'Contractor');

INSERT INTO eg_wf_types (id, module, type, link, createdby, createddate, lastmodifiedby, lastmodifieddate, enabled, grouped, typefqn, displayname, version)
SELECT nextval('seq_eg_wf_types'),
       COALESCE((SELECT id FROM eg_module WHERE name = 'EGF' LIMIT 1), 302),
       'Supplier',
       '/services/EGF/supplier/inbox/:ID',
       1, now(), 1, now(), true, false,
       'org.egov.model.masters.Supplier',
       'Supplier Master',
       0
WHERE NOT EXISTS (SELECT 1 FROM eg_wf_types WHERE type = 'Supplier');

-- Seed workflow matrix for Contractor
INSERT INTO eg_wf_matrix (id, department, objecttype, currentstate, currentstatus, pendingactions, currentdesignation, additionalrule, nextstate, nextaction, nextdesignation, nextstatus, validactions, fromqty, toqty, fromdate, todate)
SELECT nextval('SEQ_EG_WF_MATRIX'), 'ANY', 'Contractor', 'NEW', NULL, NULL, 'Accounts Officer', NULL, 'Created', 'Approval Pending', 'Commissioner', 'Created', 'Forward', NULL, NULL, '2020-04-01', '2099-04-01'
WHERE NOT EXISTS (SELECT 1 FROM eg_wf_matrix WHERE objecttype = 'Contractor' AND currentstate = 'NEW');

INSERT INTO eg_wf_matrix (id, department, objecttype, currentstate, currentstatus, pendingactions, currentdesignation, additionalrule, nextstate, nextaction, nextdesignation, nextstatus, validactions, fromqty, toqty, fromdate, todate)
SELECT nextval('SEQ_EG_WF_MATRIX'), 'ANY', 'Contractor', 'Rejected', NULL, NULL, 'Accounts Officer', NULL, 'Created', 'Approval Pending', 'Commissioner', NULL, 'Forward,Cancel', NULL, NULL, '2020-04-01', '2099-04-01'
WHERE NOT EXISTS (SELECT 1 FROM eg_wf_matrix WHERE objecttype = 'Contractor' AND currentstate = 'Rejected');

INSERT INTO eg_wf_matrix (id, department, objecttype, currentstate, currentstatus, pendingactions, currentdesignation, additionalrule, nextstate, nextaction, nextdesignation, nextstatus, validactions, fromqty, toqty, fromdate, todate)
SELECT nextval('SEQ_EG_WF_MATRIX'), 'ANY', 'Contractor', 'Created', NULL, NULL, 'Commissioner', NULL, 'END', 'END', NULL, NULL, 'Approve,Reject', NULL, NULL, '2020-04-01', '2099-04-01'
WHERE NOT EXISTS (SELECT 1 FROM eg_wf_matrix WHERE objecttype = 'Contractor' AND currentstate = 'Created');

-- Seed workflow matrix for Supplier
INSERT INTO eg_wf_matrix (id, department, objecttype, currentstate, currentstatus, pendingactions, currentdesignation, additionalrule, nextstate, nextaction, nextdesignation, nextstatus, validactions, fromqty, toqty, fromdate, todate)
SELECT nextval('SEQ_EG_WF_MATRIX'), 'ANY', 'Supplier', 'NEW', NULL, NULL, 'Accounts Officer', NULL, 'Created', 'Approval Pending', 'Commissioner', 'Created', 'Forward', NULL, NULL, '2020-04-01', '2099-04-01'
WHERE NOT EXISTS (SELECT 1 FROM eg_wf_matrix WHERE objecttype = 'Supplier' AND currentstate = 'NEW');

INSERT INTO eg_wf_matrix (id, department, objecttype, currentstate, currentstatus, pendingactions, currentdesignation, additionalrule, nextstate, nextaction, nextdesignation, nextstatus, validactions, fromqty, toqty, fromdate, todate)
SELECT nextval('SEQ_EG_WF_MATRIX'), 'ANY', 'Supplier', 'Rejected', NULL, NULL, 'Accounts Officer', NULL, 'Created', 'Approval Pending', 'Commissioner', NULL, 'Forward,Cancel', NULL, NULL, '2020-04-01', '2099-04-01'
WHERE NOT EXISTS (SELECT 1 FROM eg_wf_matrix WHERE objecttype = 'Supplier' AND currentstate = 'Rejected');

INSERT INTO eg_wf_matrix (id, department, objecttype, currentstate, currentstatus, pendingactions, currentdesignation, additionalrule, nextstate, nextaction, nextdesignation, nextstatus, validactions, fromqty, toqty, fromdate, todate)
SELECT nextval('SEQ_EG_WF_MATRIX'), 'ANY', 'Supplier', 'Created', NULL, NULL, 'Commissioner', NULL, 'END', 'END', NULL, NULL, 'Approve,Reject', NULL, NULL, '2020-04-01', '2099-04-01'
WHERE NOT EXISTS (SELECT 1 FROM eg_wf_matrix WHERE objecttype = 'Supplier' AND currentstate = 'Created');
