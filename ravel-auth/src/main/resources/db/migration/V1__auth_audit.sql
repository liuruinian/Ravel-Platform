CREATE TABLE IF NOT EXISTS ravel_auth_audit
(
    id         BIGSERIAL PRIMARY KEY,
    username   VARCHAR(128) NOT NULL,
    tenant_id  VARCHAR(64)  NOT NULL,
    event_type VARCHAR(64)  NOT NULL,
    created_at TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX IF NOT EXISTS idx_ravel_auth_audit_tenant_created
    ON ravel_auth_audit (tenant_id, created_at DESC);

