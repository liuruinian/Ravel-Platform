CREATE TABLE IF NOT EXISTS apisix_ak_custom_binds
(
    id              BIGSERIAL PRIMARY KEY,
    customer_code   VARCHAR(64)  NOT NULL,
    customer_name   VARCHAR(128) NOT NULL,
    customer_type   VARCHAR(32)  DEFAULT '',
    contact_person  VARCHAR(64)  DEFAULT '',
    contact_phone   VARCHAR(32)  DEFAULT '',
    contact_email   VARCHAR(128) DEFAULT '',
    region          VARCHAR(64)  DEFAULT '',
    app_key         VARCHAR(128) NOT NULL,
    secret_key      TEXT         NOT NULL,
    user_id         BIGINT,
    bind_status     SMALLINT     NOT NULL DEFAULT 0,
    bind_time       TIMESTAMP,
    unbind_time     TIMESTAMP,
    bind_by         VARCHAR(64)  DEFAULT '',
    status          SMALLINT     NOT NULL DEFAULT 1,
    tenant_id       VARCHAR(64)  NOT NULL DEFAULT 'default',
    remark          VARCHAR(500) DEFAULT '',
    ext_json        JSONB,
    create_by       VARCHAR(64)  DEFAULT '',
    create_time     TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_by       VARCHAR(64)  DEFAULT '',
    update_time     TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    del_flag        CHAR(1)      NOT NULL DEFAULT '0',
    version         BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT ck_apisix_app_key CHECK (app_key ~ '^[A-Za-z0-9._:@-]{1,128}$'),
    CONSTRAINT ck_apisix_bind_status CHECK (bind_status IN (0, 1)),
    CONSTRAINT ck_apisix_binding CHECK ((bind_status = 0 AND user_id IS NULL) OR (bind_status = 1 AND user_id IS NOT NULL)),
    CONSTRAINT ck_apisix_deleted CHECK (del_flag IN ('0', '1')),
    CONSTRAINT ck_apisix_deleted_binding CHECK (del_flag = '0' OR (bind_status = 0 AND status = 0)),
    CONSTRAINT ck_apisix_ext CHECK (ext_json IS NULL OR (jsonb_typeof(ext_json) = 'object' AND octet_length(ext_json::text) <= 8192)),
    CONSTRAINT ck_apisix_secret CHECK (secret_key LIKE 'AK:%'),
    CONSTRAINT ck_apisix_status CHECK (status IN (0, 1)),
    CONSTRAINT ck_apisix_version CHECK (version >= 0)
);

CREATE INDEX IF NOT EXISTS idx_apisix_binding ON apisix_ak_custom_binds (tenant_id, bind_status, status) WHERE del_flag = '0';
CREATE INDEX IF NOT EXISTS idx_apisix_tenant ON apisix_ak_custom_binds (tenant_id) WHERE del_flag = '0';
CREATE INDEX IF NOT EXISTS idx_apisix_user ON apisix_ak_custom_binds (user_id) WHERE del_flag = '0';
CREATE UNIQUE INDEX IF NOT EXISTS uk_apisix_app_key ON apisix_ak_custom_binds (app_key);
CREATE UNIQUE INDEX IF NOT EXISTS uk_apisix_customer_tenant ON apisix_ak_custom_binds (tenant_id, customer_code) WHERE del_flag = '0';

COMMENT ON TABLE apisix_ak_custom_binds IS 'APISIX HMAC客户身份绑定；APISIX 侧 Consumer/HMAC 凭证由本系统同步维护；本表不参与验签';
COMMENT ON COLUMN apisix_ak_custom_binds.secret_key IS 'AES-GCM密文副本，禁止查询输出或写入授权缓存';
COMMENT ON COLUMN apisix_ak_custom_binds.app_key IS 'APISIX HMAC credential username；全局唯一，删除后不复用';
COMMENT ON COLUMN apisix_ak_custom_binds.status IS '1启用，0禁用；默认启用未绑定不能访问';
COMMENT ON COLUMN apisix_ak_custom_binds.tenant_id IS '认证上下文确定的归属租户，创建后不可修改';

CREATE TABLE IF NOT EXISTS ravel_openapi_source
(
    id                    BIGSERIAL PRIMARY KEY,
    source_code           VARCHAR(128)  NOT NULL UNIQUE,
    display_name          VARCHAR(256)  NOT NULL,
    document_url          VARCHAR(1024) NOT NULL,
    service_name          VARCHAR(128)  NOT NULL,
    allowed_host          VARCHAR(255)  NOT NULL,
    enabled               BOOLEAN       NOT NULL DEFAULT TRUE,
    credential_secret_ref VARCHAR(256),
    document_checksum     VARCHAR(128),
    last_sync_status      VARCHAR(32)   NOT NULL DEFAULT 'NEVER',
    last_sync_error       TEXT,
    last_synced_at        TIMESTAMPTZ,
    created_by            VARCHAR(64)   NOT NULL DEFAULT '',
    created_at            TIMESTAMPTZ   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_by            VARCHAR(64)   NOT NULL DEFAULT '',
    updated_at            TIMESTAMPTZ   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_ravel_openapi_source_status CHECK (last_sync_status IN ('NEVER', 'RUNNING', 'SUCCEEDED', 'FAILED'))
);

CREATE TABLE IF NOT EXISTS ravel_api_route_catalog
(
    id                  BIGSERIAL PRIMARY KEY,
    route_code          VARCHAR(128)  NOT NULL UNIQUE,
    openapi_source_code VARCHAR(128)  NOT NULL REFERENCES ravel_openapi_source (source_code),
    operation_id        VARCHAR(256),
    http_method         VARCHAR(16)   NOT NULL,
    uri_pattern         VARCHAR(512)  NOT NULL,
    service_name        VARCHAR(128)  NOT NULL,
    upstream_url        VARCHAR(1024) NOT NULL,
    auth_required       BOOLEAN       NOT NULL DEFAULT TRUE,
    acl_enabled         BOOLEAN       NOT NULL DEFAULT TRUE,
    status              VARCHAR(16)   NOT NULL DEFAULT 'ACTIVE',
    route_version       BIGINT        NOT NULL DEFAULT 0,
    last_sync_status    VARCHAR(32)   NOT NULL DEFAULT 'PENDING',
    last_sync_error     TEXT,
    last_synced_at      TIMESTAMPTZ,
    del_flag            CHAR(1)       NOT NULL DEFAULT '0',
    created_by          VARCHAR(64)   NOT NULL DEFAULT '',
    created_at          TIMESTAMPTZ   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_by          VARCHAR(64)   NOT NULL DEFAULT '',
    updated_at          TIMESTAMPTZ   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_ravel_api_route_method CHECK (http_method IN ('GET', 'POST', 'PUT', 'PATCH', 'DELETE', 'HEAD', 'OPTIONS')),
    CONSTRAINT ck_ravel_api_route_auth CHECK (auth_required = TRUE AND acl_enabled = TRUE),
    CONSTRAINT ck_ravel_api_route_status CHECK (status IN ('ACTIVE', 'DISABLED', 'STALE')),
    CONSTRAINT ck_ravel_api_route_sync_status CHECK (last_sync_status IN ('PENDING', 'RUNNING', 'SUCCEEDED', 'FAILED', 'DEAD')),
    CONSTRAINT ck_ravel_api_route_deleted CHECK (del_flag IN ('0', '1')),
    CONSTRAINT ck_ravel_api_route_version CHECK (route_version >= 0)
);
CREATE INDEX IF NOT EXISTS idx_ravel_api_route_source_status ON ravel_api_route_catalog (openapi_source_code, status) WHERE del_flag = '0';

CREATE TABLE IF NOT EXISTS ravel_api_key_route_grant
(
    id          BIGSERIAL PRIMARY KEY,
    tenant_id   VARCHAR(64) NOT NULL REFERENCES ravel_tenant (id),
    api_key_id  BIGINT      NOT NULL REFERENCES apisix_ak_custom_binds (id),
    route_id    BIGINT      NOT NULL REFERENCES ravel_api_route_catalog (id),
    status      VARCHAR(16) NOT NULL DEFAULT 'ACTIVE',
    grant_version BIGINT    NOT NULL DEFAULT 0,
    granted_by  VARCHAR(64) NOT NULL DEFAULT '',
    granted_at  TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    revoked_at  TIMESTAMPTZ,
    del_flag    CHAR(1)     NOT NULL DEFAULT '0',
    CONSTRAINT ck_ravel_api_key_route_grant_status CHECK (status IN ('ACTIVE', 'REVOKED')),
    CONSTRAINT ck_ravel_api_key_route_grant_deleted CHECK (del_flag IN ('0', '1')),
    CONSTRAINT ck_ravel_api_key_route_grant_version CHECK (grant_version >= 0)
);
CREATE UNIQUE INDEX IF NOT EXISTS uk_ravel_api_key_route_grant
    ON ravel_api_key_route_grant (tenant_id, api_key_id, route_id) WHERE del_flag = '0';
CREATE INDEX IF NOT EXISTS idx_ravel_api_key_route_grant_key
    ON ravel_api_key_route_grant (tenant_id, api_key_id, status) WHERE del_flag = '0';
CREATE INDEX IF NOT EXISTS idx_ravel_api_key_route_grant_route
    ON ravel_api_key_route_grant (route_id, status) WHERE del_flag = '0';

CREATE TABLE IF NOT EXISTS ravel_api_gateway_sync_attempt
(
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    outbox_event_id  VARCHAR(36)  NOT NULL,
    target_code      VARCHAR(128) NOT NULL,
    resource_type    VARCHAR(32)  NOT NULL,
    resource_id      VARCHAR(128) NOT NULL,
    desired_version  BIGINT       NOT NULL DEFAULT 0,
    status           VARCHAR(32)  NOT NULL DEFAULT 'PENDING',
    attempt_count    INTEGER      NOT NULL DEFAULT 0,
    last_error      TEXT,
    next_retry_at   TIMESTAMPTZ,
    completed_at    TIMESTAMPTZ,
    created_at      TIMESTAMPTZ   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMPTZ   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_ravel_api_gateway_sync_status CHECK (status IN ('PENDING', 'RUNNING', 'SUCCEEDED', 'FAILED', 'DEAD')),
    CONSTRAINT ck_ravel_api_gateway_sync_attempt_count CHECK (attempt_count >= 0),
    CONSTRAINT uk_ravel_api_gateway_sync_attempt UNIQUE (outbox_event_id, target_code, resource_type, resource_id)
);
CREATE INDEX IF NOT EXISTS idx_ravel_api_gateway_sync_pending
    ON ravel_api_gateway_sync_attempt (status, next_retry_at, updated_at);

CREATE TABLE IF NOT EXISTS ravel_audit_event
(
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id       VARCHAR(64),
    operator_id     VARCHAR(128) NOT NULL DEFAULT '',
    operator_name   VARCHAR(128) NOT NULL DEFAULT '',
    action_code     VARCHAR(128) NOT NULL,
    resource_type   VARCHAR(128) NOT NULL,
    resource_id     VARCHAR(128),
    target_code     VARCHAR(128),
    result          VARCHAR(32)  NOT NULL,
    error_summary   VARCHAR(2000),
    occurred_at     TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_ravel_audit_result CHECK (result IN ('SUCCESS', 'FAILURE', 'PENDING'))
);
CREATE INDEX IF NOT EXISTS idx_ravel_audit_tenant_time ON ravel_audit_event (tenant_id, occurred_at DESC);
CREATE INDEX IF NOT EXISTS idx_ravel_audit_resource_time ON ravel_audit_event (resource_type, resource_id, occurred_at DESC);

ALTER TABLE ravel_product_package
    ADD COLUMN IF NOT EXISTS quota_json JSONB NOT NULL DEFAULT '{}'::jsonb;
UPDATE ravel_product_package SET quota_json = quota_json || '{"apiKeyRoutes": 50}'::jsonb
WHERE code = 'starter' AND NOT (quota_json ? 'apiKeyRoutes');
UPDATE ravel_product_package SET quota_json = quota_json || '{"apiKeyRoutes": 500}'::jsonb
WHERE code = 'growth' AND NOT (quota_json ? 'apiKeyRoutes');

INSERT INTO ravel_permission (tenant_id, permission_code, permission_type, resource_code, action_code)
SELECT tenants.tenant_id, permissions.permission_code, 'API', permissions.resource_code, permissions.action_code
FROM (VALUES ('demo'), ('platform')) AS tenants(tenant_id)
CROSS JOIN (VALUES
    ('api-key:read', 'api-key', 'read'),
    ('api-key:create', 'api-key', 'create'),
    ('api-key:update', 'api-key', 'update'),
    ('api-key:bind', 'api-key', 'bind'),
    ('api-key:rotate', 'api-key', 'rotate'),
    ('api-key:delete', 'api-key', 'delete'),
    ('api-key:authorize', 'api-key', 'authorize'),
    ('api-route:read', 'api-route', 'read'),
    ('api-route:sync', 'api-route', 'sync'),
    ('api-gateway-sync:manage', 'api-gateway-sync', 'manage')
) AS permissions(permission_code, resource_code, action_code)
WHERE EXISTS (SELECT 1 FROM ravel_tenant t WHERE t.id = tenants.tenant_id)
ON CONFLICT (tenant_id, permission_code) DO NOTHING;

INSERT INTO ravel_menu (tenant_id, parent_id, name, path, component, permission, menu_type, icon, sort_order)
SELECT 'demo', parent.id, 'API-Key 管理', '/api-keys', 'api-key', 'api-key:read', 'MENU', 'key', 8
FROM ravel_menu parent
WHERE parent.tenant_id = 'demo' AND parent.path = '/access'
  AND NOT EXISTS (SELECT 1 FROM ravel_menu m WHERE m.tenant_id = 'demo' AND m.path = '/api-keys');
INSERT INTO ravel_menu (tenant_id, parent_id, name, path, component, permission, menu_type, icon, sort_order)
SELECT 'demo', parent.id, 'API 路由', '/api-routes', 'api-route', 'api-route:read', 'MENU', 'route', 9
FROM ravel_menu parent
WHERE parent.tenant_id = 'demo' AND parent.path = '/access'
  AND NOT EXISTS (SELECT 1 FROM ravel_menu m WHERE m.tenant_id = 'demo' AND m.path = '/api-routes');
INSERT INTO ravel_role_menu (tenant_id, role_id, menu_id)
SELECT 'demo', r.id, m.id
FROM ravel_role r JOIN ravel_menu m ON m.tenant_id = r.tenant_id
WHERE r.tenant_id = 'demo' AND r.code = 'PLATFORM_ADMIN' AND m.path IN ('/api-keys', '/api-routes')
ON CONFLICT DO NOTHING;
