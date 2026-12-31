-- LGD State Master
CREATE TABLE IF NOT EXISTS ug_lgd_state (
    state_code INTEGER PRIMARY KEY,
    state_name_english VARCHAR(255),
    state_name_local VARCHAR(255),
    short_name VARCHAR(100),
    census2011_code VARCHAR(20),
    census2001_code VARCHAR(20),
    effective_date TIMESTAMP,
    last_updated TIMESTAMP,
    major_version INTEGER,
    minor_version INTEGER,
    state_or_ut VARCHAR(20),
    transaction_id BIGINT,
    operation_code INTEGER,
    transaction_description TEXT,
    is_active BOOLEAN,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- LGD District Master
CREATE TABLE IF NOT EXISTS ug_lgd_district (
    district_code INTEGER PRIMARY KEY,
    district_name_english VARCHAR(255),
    district_name_local VARCHAR(255),
    state_code INTEGER,
    census2011_code VARCHAR(20),
    census2001_code VARCHAR(20),
    effective_date TIMESTAMP,
    last_updated TIMESTAMP,
    major_version INTEGER,
    minor_version INTEGER,
    transaction_id BIGINT,
    operation_code INTEGER,
    short_name_of_district VARCHAR(255),
    transaction_description TEXT,
    pesa_status VARCHAR(50),
    is_active BOOLEAN,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_lgd_district_state
        FOREIGN KEY (state_code)
        REFERENCES ug_lgd_state(state_code)
);

-- LGD ULB Master
CREATE TABLE IF NOT EXISTS ug_lgd_ulb (
    local_body_code INTEGER PRIMARY KEY,
    local_body_name_english VARCHAR(255),
    local_body_name_local VARCHAR(255),
    local_body_type_code INTEGER,
    local_body_type_name VARCHAR(255),
    state_code INTEGER,
    census2011_code VARCHAR(20),
    census2001_code VARCHAR(20),
    effective_date TIMESTAMP,
    last_updated TIMESTAMP,
    major_version INTEGER,
    minor_version INTEGER,
    transaction_id BIGINT,
    operation_code INTEGER,
    transaction_description TEXT,
    is_active BOOLEAN,
    coverage TEXT,
    parent_local_body_code INTEGER,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_lgd_ulb_state
        FOREIGN KEY (state_code)
        REFERENCES ug_lgd_state(state_code)
);


CREATE TABLE IF NOT EXISTS ug_lgd_audit_log (
    id BIGSERIAL PRIMARY KEY,
    entity_type VARCHAR(50) NOT NULL,
    entity_id VARCHAR(100) NOT NULL,
    operation VARCHAR(20) NOT NULL,
    old_data JSONB,
    new_data JSONB,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_lgd_audit_entity
ON ug_lgd_audit_log (entity_type, entity_id);

CREATE INDEX IF NOT EXISTS idx_lgd_audit_created_at
ON ug_lgd_audit_log (created_at);


CREATE INDEX idx_lgd_district_state_code
ON ug_lgd_district(state_code);

CREATE INDEX idx_lgd_ulb_state_code
ON ug_lgd_ulb(state_code);

CREATE INDEX idx_lgd_ulb_type_code
ON ug_lgd_ulb(local_body_type_code);

CREATE INDEX idx_lgd_ulb_active
ON ug_lgd_ulb(is_active);