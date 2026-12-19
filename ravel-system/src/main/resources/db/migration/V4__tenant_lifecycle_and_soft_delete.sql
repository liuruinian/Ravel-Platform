ALTER TABLE IF EXISTS ravel_tenant
    ADD COLUMN IF NOT EXISTS isolation_mode VARCHAR(32) NOT NULL DEFAULT 'SHARED_SCHEMA',
    ADD COLUMN IF NOT EXISTS deleted_at     TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS purge_after    TIMESTAMPTZ;

UPDATE ravel_tenant
SET status = 'PENDING'
WHERE status IS NULL;

ALTER TABLE IF EXISTS ravel_tenant
    DROP CONSTRAINT IF EXISTS ck_ravel_tenant_status;

ALTER TABLE IF EXISTS ravel_tenant
    ADD CONSTRAINT ck_ravel_tenant_status
        CHECK (status IN ('PENDING', 'ACTIVE', 'SUSPENDED', 'DELETED'));


ALTER TABLE IF EXISTS ravel_user
    ADD COLUMN IF NOT EXISTS deleted_at TIMESTAMPTZ;
ALTER TABLE IF EXISTS ravel_org
    ADD COLUMN IF NOT EXISTS deleted_at TIMESTAMPTZ;
ALTER TABLE IF EXISTS ravel_role
    ADD COLUMN IF NOT EXISTS deleted_at TIMESTAMPTZ;
ALTER TABLE IF EXISTS ravel_menu
    ADD COLUMN IF NOT EXISTS deleted_at TIMESTAMPTZ;

ALTER TABLE IF EXISTS ravel_tenant_package
    ADD COLUMN IF NOT EXISTS grace_until TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS deleted_at  TIMESTAMPTZ;

CREATE INDEX IF NOT EXISTS idx_ravel_tenant_purge_after
    ON ravel_tenant (purge_after)
    WHERE status = 'DELETED';
