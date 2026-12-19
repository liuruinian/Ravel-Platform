ALTER TABLE IF EXISTS ravel_tenant
    DROP CONSTRAINT IF EXISTS ck_ravel_tenant_isolation_mode;

ALTER TABLE IF EXISTS ravel_tenant
    ADD CONSTRAINT ck_ravel_tenant_isolation_mode
        CHECK (isolation_mode IN ('SHARED_SCHEMA', 'DEDICATED_DATABASE', 'HYBRID'));
