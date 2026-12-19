CREATE TABLE IF NOT EXISTS ravel_tenant_setting
(
    tenant_id     VARCHAR(64)  NOT NULL REFERENCES ravel_tenant (id),
    setting_key   VARCHAR(128) NOT NULL,
    setting_value TEXT,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (tenant_id, setting_key)
);
CREATE INDEX IF NOT EXISTS idx_ravel_tenant_setting_tenant ON ravel_tenant_setting (tenant_id);
