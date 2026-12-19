ALTER TABLE IF EXISTS ravel_tenant_package
    ADD COLUMN IF NOT EXISTS quota_state       VARCHAR(32) NOT NULL DEFAULT 'NORMAL',
    ADD COLUMN IF NOT EXISTS remediation_until TIMESTAMPTZ;

ALTER TABLE IF EXISTS ravel_tenant_package
    DROP CONSTRAINT IF EXISTS ck_ravel_tenant_package_quota_state;

ALTER TABLE IF EXISTS ravel_tenant_package
    ADD CONSTRAINT ck_ravel_tenant_package_quota_state
        CHECK (quota_state IN ('NORMAL', 'DOWNGRADE_REMEDIATION'));

CREATE TABLE IF NOT EXISTS ravel_tenant_quota_usage
(
    tenant_id   VARCHAR(64)  NOT NULL REFERENCES ravel_tenant (id),
    quota_code  VARCHAR(128) NOT NULL,
    used_amount BIGINT       NOT NULL DEFAULT 0,
    quota_limit BIGINT       NOT NULL DEFAULT 0,
    version     BIGINT       NOT NULL DEFAULT 0,
    updated_at  TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (tenant_id, quota_code),
    CONSTRAINT ck_ravel_tenant_quota_usage_non_negative
        CHECK (used_amount >= 0 AND quota_limit >= 0)
);
