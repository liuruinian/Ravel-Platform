CREATE TABLE IF NOT EXISTS ravel_file_asset (
    id VARCHAR(64) PRIMARY KEY,
    tenant_id VARCHAR(64) NOT NULL,
    name VARCHAR(512) NOT NULL,
    object_key VARCHAR(1024) NOT NULL,
    content_type VARCHAR(256),
    size BIGINT NOT NULL,
    uploaded_by VARCHAR(128),
    uploaded_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE',
    deleted_at TIMESTAMPTZ
);
CREATE INDEX IF NOT EXISTS idx_ravel_file_asset_tenant_active
    ON ravel_file_asset (tenant_id, uploaded_at DESC)
    WHERE deleted_at IS NULL;
