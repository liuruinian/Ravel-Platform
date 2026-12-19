CREATE TABLE IF NOT EXISTS ravel_permission
(
    id                     BIGSERIAL PRIMARY KEY,
    tenant_id              VARCHAR(64)  NOT NULL REFERENCES ravel_tenant (id),
    permission_code        VARCHAR(256) NOT NULL,
    permission_type        VARCHAR(32)  NOT NULL,
    resource_code          VARCHAR(256) NOT NULL,
    action_code            VARCHAR(128),
    row_policy_mode        VARCHAR(16),
    row_policy_expression  TEXT,
    field_name             VARCHAR(256),
    field_mask_strategy    VARCHAR(32),
    field_mask_prefix      INTEGER,
    field_mask_suffix      INTEGER,
    field_mask_replacement VARCHAR(128),
    status                 VARCHAR(32)  NOT NULL DEFAULT 'ACTIVE',
    deleted_at             TIMESTAMPTZ,
    created_at             TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at             TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_ravel_permission_tenant_code UNIQUE (tenant_id, permission_code),
    CONSTRAINT ck_ravel_permission_type CHECK (permission_type IN ('MENU', 'BUTTON', 'API', 'ROW', 'FIELD')),
    CONSTRAINT ck_ravel_permission_row_mode CHECK (row_policy_mode IS NULL OR row_policy_mode IN ('DSL', 'SQL')),
    CONSTRAINT ck_ravel_permission_field_strategy CHECK (field_mask_strategy IS NULL OR
                                                         field_mask_strategy IN ('MASK', 'HASH', 'PARTIAL', 'HIDDEN')),
    CONSTRAINT ck_ravel_permission_status CHECK (status IN ('ACTIVE', 'DISABLED', 'DELETED'))
);

CREATE INDEX IF NOT EXISTS idx_ravel_permission_tenant_type
    ON ravel_permission (tenant_id, permission_type, status)
    WHERE deleted_at IS NULL;

CREATE TABLE IF NOT EXISTS ravel_role_permission
(
    tenant_id     VARCHAR(64) NOT NULL REFERENCES ravel_tenant (id),
    role_id       BIGINT      NOT NULL REFERENCES ravel_role (id),
    permission_id BIGINT      NOT NULL REFERENCES ravel_permission (id),
    created_at    TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (tenant_id, role_id, permission_id)
);
