CREATE TABLE IF NOT EXISTS ravel_generator_project (
    id VARCHAR(64) PRIMARY KEY,
    tenant_id VARCHAR(64) NOT NULL,
    name VARCHAR(128) NOT NULL,
    description VARCHAR(512),
    database_type VARCHAR(64) NOT NULL,
    table_name VARCHAR(256) NOT NULL,
    package_name VARCHAR(256) NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE'
);
CREATE INDEX IF NOT EXISTS idx_ravel_generator_project_tenant ON ravel_generator_project (tenant_id, updated_at DESC);

CREATE TABLE IF NOT EXISTS ravel_scheduled_job (
    id VARCHAR(64) PRIMARY KEY,
    tenant_id VARCHAR(64) NOT NULL,
    name VARCHAR(128) NOT NULL,
    cron_expression VARCHAR(128) NOT NULL,
    handler VARCHAR(256) NOT NULL,
    retry_policy VARCHAR(128),
    status VARCHAR(32) NOT NULL DEFAULT 'RUNNING',
    last_run_at TIMESTAMPTZ,
    last_result VARCHAR(256)
);
CREATE INDEX IF NOT EXISTS idx_ravel_scheduled_job_tenant ON ravel_scheduled_job (tenant_id, name);
