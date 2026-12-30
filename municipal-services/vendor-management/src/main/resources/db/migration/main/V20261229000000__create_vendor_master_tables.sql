CREATE TABLE IF NOT EXISTS ug_vendor_master (
    vendor_master_id VARCHAR(64) PRIMARY KEY,
    vendor_id VARCHAR(64),
    tenant_id VARCHAR(64) NOT NULL,
    code VARCHAR(64) NOT NULL,
    name VARCHAR(100) NOT NULL,
    vendor_email VARCHAR(255),
    contact_person VARCHAR(100) NOT NULL,
    vendor_mobile_number VARCHAR(15) NOT NULL,
    ifsc_code VARCHAR(11),
    bank VARCHAR(100),
    bank_account_number VARCHAR(20),
    narration VARCHAR(500),
    pan_no VARCHAR(15),
    gst_tin_no VARCHAR(15),
    gst_registered_state VARCHAR(100),
    vendor_type VARCHAR(64) NOT NULL,
    registration_no VARCHAR(50),
    entity_type VARCHAR(32),
    correspondence_address_line1 VARCHAR(250),
    correspondence_address_line2 VARCHAR(250),
    correspondence_city VARCHAR(100),
    correspondence_state VARCHAR(100),
    correspondence_pin VARCHAR(6),
    permanent_address_line1 VARCHAR(250),
    permanent_address_line2 VARCHAR(250),
    permanent_city VARCHAR(100),
    permanent_state VARCHAR(100),
    permanent_pin VARCHAR(6),
    fax_number VARCHAR(20),
    company_website_url VARCHAR(255),
    previous_name VARCHAR(100),
    blacklist_reason VARCHAR(500),
    blacklist_order_reference VARCHAR(100),
    application_number VARCHAR(64),
    integration_mode VARCHAR(32) NOT NULL,
    approval_status VARCHAR(32),
    status VARCHAR(64) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    epf_no VARCHAR(30),
    esi_no VARCHAR(20),
    revision BIGINT NOT NULL DEFAULT 0,
    configuration_version VARCHAR(64),
    review_id VARCHAR(64),
    submitted_by VARCHAR(64),
    pending_snapshot TEXT,
    published BOOLEAN NOT NULL DEFAULT FALSE,
    audit_created_by VARCHAR(64),
    audit_last_modified_by VARCHAR(64),
    audit_created_time BIGINT,
    audit_last_modified_time BIGINT
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_vendor_master_tenant_code
    ON ug_vendor_master (tenant_id, LOWER(code));

CREATE UNIQUE INDEX IF NOT EXISTS uq_vendor_master_tenant_active_pan
    ON ug_vendor_master (tenant_id, UPPER(pan_no))
    WHERE active AND pan_no IS NOT NULL;

CREATE UNIQUE INDEX IF NOT EXISTS uq_vendor_master_tenant_active_gst
    ON ug_vendor_master (tenant_id, UPPER(gst_tin_no))
    WHERE active AND gst_tin_no IS NOT NULL;

CREATE TABLE IF NOT EXISTS ug_vendor_master_revision (
    vendor_master_id VARCHAR(64) NOT NULL,
    revision BIGINT NOT NULL,
    tenant_id VARCHAR(64) NOT NULL,
    request_key VARCHAR(128) NOT NULL,
    actor VARCHAR(64) NOT NULL,
    action VARCHAR(64) NOT NULL,
    remark TEXT,
    occurred_at BIGINT NOT NULL,
    snapshot TEXT NOT NULL,
    request_body TEXT NOT NULL,
    sent BOOLEAN NOT NULL DEFAULT FALSE,
    PRIMARY KEY (vendor_master_id, revision),
    UNIQUE (tenant_id, actor, request_key)
);

CREATE INDEX IF NOT EXISTS ug_vendor_master_unsent
    ON ug_vendor_master_revision (occurred_at)
    WHERE NOT sent;

CREATE TABLE IF NOT EXISTS ug_vendor_master_audit (
    vendor_master_id VARCHAR(64) NOT NULL,
    revision BIGINT NOT NULL,
    tenant_id VARCHAR(64) NOT NULL,
    actor VARCHAR(64) NOT NULL,
    action VARCHAR(64) NOT NULL,
    occurred_at BIGINT NOT NULL,
    PRIMARY KEY (vendor_master_id, revision)
);

-- Referenced by works.vendor.application.number and works.vendor.code in MDMS IdFormat.json.
CREATE SEQUENCE IF NOT EXISTS seq_eg_wf_vendor;
CREATE SEQUENCE IF NOT EXISTS seq_eg_works_vendor_code;
