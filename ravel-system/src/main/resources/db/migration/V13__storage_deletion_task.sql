CREATE TABLE IF NOT EXISTS ravel_storage_deletion_task (
    id VARCHAR(64) PRIMARY KEY,
    tenant_id VARCHAR(64) NOT NULL,
    file_id VARCHAR(64) NOT NULL,
    object_key VARCHAR(1024) NOT NULL,
    status VARCHAR(32) NOT NULL DEFAULT 'NEW',
    attempt_count INTEGER NOT NULL DEFAULT 0,
    next_attempt_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    processed_at TIMESTAMPTZ,
    last_error VARCHAR(4000)
);
CREATE INDEX IF NOT EXISTS idx_ravel_storage_deletion_task_pending
    ON ravel_storage_deletion_task (status, next_attempt_at, created_at);
CREATE INDEX IF NOT EXISTS idx_ravel_storage_deletion_task_tenant
    ON ravel_storage_deletion_task (tenant_id, created_at);

CREATE TABLE IF NOT EXISTS ravel_storage_deletion_dead_letter (
    task_id VARCHAR(64) PRIMARY KEY,
    tenant_id VARCHAR(64) NOT NULL,
    file_id VARCHAR(64) NOT NULL,
    object_key VARCHAR(1024) NOT NULL,
    attempt_count INTEGER NOT NULL,
    last_error VARCHAR(4000),
    dead_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX IF NOT EXISTS idx_ravel_storage_deletion_dead_letter_tenant
    ON ravel_storage_deletion_dead_letter (tenant_id, dead_at);
