CREATE TABLE IF NOT EXISTS ravel_tenant
(
    id         VARCHAR(64) PRIMARY KEY,
    name       VARCHAR(128) NOT NULL,
    status     VARCHAR(32)  NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX IF NOT EXISTS idx_ravel_tenant_status ON ravel_tenant (status);

CREATE TABLE IF NOT EXISTS ravel_org
(
    id         BIGSERIAL PRIMARY KEY,
    tenant_id  VARCHAR(64)  NOT NULL REFERENCES ravel_tenant (id),
    parent_id  BIGINT REFERENCES ravel_org (id),
    name       VARCHAR(128) NOT NULL,
    status     VARCHAR(32)  NOT NULL DEFAULT 'ACTIVE',
    sort_order INTEGER      NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX IF NOT EXISTS idx_ravel_org_tenant_parent ON ravel_org (tenant_id, parent_id);

CREATE TABLE IF NOT EXISTS ravel_user
(
    id            BIGSERIAL PRIMARY KEY,
    tenant_id     VARCHAR(64)  NOT NULL REFERENCES ravel_tenant (id),
    username      VARCHAR(128) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    display_name  VARCHAR(128) NOT NULL,
    email         VARCHAR(255),
    phone         VARCHAR(32),
    status        VARCHAR(32)  NOT NULL DEFAULT 'ACTIVE',
    org_id        BIGINT REFERENCES ravel_org (id),
    last_login_at TIMESTAMPTZ,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_ravel_user_tenant_username UNIQUE (tenant_id, username)
);
CREATE INDEX IF NOT EXISTS idx_ravel_user_tenant_status ON ravel_user (tenant_id, status);

CREATE TABLE IF NOT EXISTS ravel_role
(
    id          BIGSERIAL PRIMARY KEY,
    tenant_id   VARCHAR(64)  NOT NULL REFERENCES ravel_tenant (id),
    code        VARCHAR(128) NOT NULL,
    name        VARCHAR(128) NOT NULL,
    description VARCHAR(512),
    status      VARCHAR(32)  NOT NULL DEFAULT 'ACTIVE',
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_ravel_role_tenant_code UNIQUE (tenant_id, code)
);

CREATE TABLE IF NOT EXISTS ravel_menu
(
    id         BIGSERIAL PRIMARY KEY,
    tenant_id  VARCHAR(64)  NOT NULL REFERENCES ravel_tenant (id),
    parent_id  BIGINT REFERENCES ravel_menu (id),
    name       VARCHAR(128) NOT NULL,
    path       VARCHAR(255),
    component  VARCHAR(255),
    permission VARCHAR(255),
    menu_type  VARCHAR(32)  NOT NULL DEFAULT 'MENU',
    icon       VARCHAR(128),
    sort_order INTEGER      NOT NULL DEFAULT 0,
    visible    BOOLEAN      NOT NULL DEFAULT TRUE,
    status     VARCHAR(32)  NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_ravel_menu_tenant_path UNIQUE (tenant_id, path)
);
CREATE INDEX IF NOT EXISTS idx_ravel_menu_tenant_parent ON ravel_menu (tenant_id, parent_id);

CREATE TABLE IF NOT EXISTS ravel_user_role
(
    tenant_id VARCHAR(64) NOT NULL REFERENCES ravel_tenant (id),
    user_id   BIGINT      NOT NULL REFERENCES ravel_user (id) ON DELETE CASCADE,
    role_id   BIGINT      NOT NULL REFERENCES ravel_role (id) ON DELETE CASCADE,
    PRIMARY KEY (tenant_id, user_id, role_id)
);
CREATE INDEX IF NOT EXISTS idx_ravel_user_role_user ON ravel_user_role (tenant_id, user_id);

CREATE TABLE IF NOT EXISTS ravel_role_menu
(
    tenant_id VARCHAR(64) NOT NULL REFERENCES ravel_tenant (id),
    role_id   BIGINT      NOT NULL REFERENCES ravel_role (id) ON DELETE CASCADE,
    menu_id   BIGINT      NOT NULL REFERENCES ravel_menu (id) ON DELETE CASCADE,
    PRIMARY KEY (tenant_id, role_id, menu_id)
);

CREATE TABLE IF NOT EXISTS ravel_product_package
(
    id          BIGSERIAL PRIMARY KEY,
    code        VARCHAR(128)   NOT NULL UNIQUE,
    name        VARCHAR(128)   NOT NULL,
    description VARCHAR(512),
    price       NUMERIC(18, 2) NOT NULL DEFAULT 0,
    currency    VARCHAR(16)    NOT NULL DEFAULT 'CNY',
    quota_json  JSONB          NOT NULL DEFAULT '{}'::jsonb,
    status      VARCHAR(32)    NOT NULL DEFAULT 'ACTIVE',
    created_at  TIMESTAMPTZ    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  TIMESTAMPTZ    NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS ravel_tenant_package
(
    tenant_id  VARCHAR(64) PRIMARY KEY REFERENCES ravel_tenant (id),
    package_id BIGINT      NOT NULL REFERENCES ravel_product_package (id),
    status     VARCHAR(32) NOT NULL DEFAULT 'ACTIVE',
    starts_at  TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    expires_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

INSERT INTO ravel_tenant (id, name, status)
VALUES ('platform', 'Ravel 平台', 'ACTIVE')
ON CONFLICT (id) DO NOTHING;
INSERT INTO ravel_tenant (id, name, status)
VALUES ('demo', '演示企业', 'ACTIVE')
ON CONFLICT (id) DO NOTHING;

INSERT INTO ravel_org (tenant_id, name, status, sort_order)
SELECT 'demo', '总部', 'ACTIVE', 0
WHERE NOT EXISTS (SELECT 1 FROM ravel_org WHERE tenant_id = 'demo' AND name = '总部');

INSERT INTO ravel_role (tenant_id, code, name, description)
VALUES ('demo', 'PLATFORM_ADMIN', '平台管理员', '企业平台的全量管理权限')
ON CONFLICT (tenant_id, code) DO NOTHING;
INSERT INTO ravel_role (tenant_id, code, name, description)
VALUES ('demo', 'TENANT_ADMIN', '企业管理员', '企业内部管理权限')
ON CONFLICT (tenant_id, code) DO NOTHING;
INSERT INTO ravel_role (tenant_id, code, name, description)
VALUES ('platform', 'PLATFORM_ADMIN', '平台管理员', '平台全局管理权限')
ON CONFLICT (tenant_id, code) DO NOTHING;

INSERT INTO ravel_user (tenant_id, username, password_hash, display_name, status, org_id)
SELECT 'demo',
       'admin',
       '{bcrypt}$2b$12$jBviQA6hxYr4dKRnLgSK..CGk6A81HXF4NVpwWMAVjsWyl9z6DTeO',
       '演示管理员',
       'ACTIVE',
       o.id
FROM ravel_org o
WHERE o.tenant_id = 'demo'
  AND o.name = '总部'
  AND NOT EXISTS (SELECT 1 FROM ravel_user WHERE tenant_id = 'demo' AND username = 'admin');

INSERT INTO ravel_user (tenant_id, username, password_hash, display_name, status)
SELECT 'platform',
       'admin',
       '{bcrypt}$2b$12$jBviQA6hxYr4dKRnLgSK..CGk6A81HXF4NVpwWMAVjsWyl9z6DTeO',
       'Ravel 平台管理员',
       'ACTIVE'
WHERE NOT EXISTS (SELECT 1 FROM ravel_user WHERE tenant_id = 'platform' AND username = 'admin');

INSERT INTO ravel_user_role (tenant_id, user_id, role_id)
SELECT 'platform', u.id, r.id
FROM ravel_user u
         JOIN ravel_role r ON r.tenant_id = u.tenant_id AND r.code = 'PLATFORM_ADMIN'
WHERE u.tenant_id = 'platform'
  AND u.username = 'admin'
ON CONFLICT DO NOTHING;
INSERT INTO ravel_user_role (tenant_id, user_id, role_id)
SELECT 'demo', u.id, r.id
FROM ravel_user u
         JOIN ravel_role r ON r.tenant_id = u.tenant_id AND r.code = 'PLATFORM_ADMIN'
WHERE u.tenant_id = 'demo'
  AND u.username = 'admin'
ON CONFLICT DO NOTHING;

INSERT INTO ravel_menu (tenant_id, parent_id, name, path, component, permission, menu_type, icon, sort_order)
SELECT 'demo',
       NULL,
       '工作台',
       '/dashboard',
       'dashboard',
       'dashboard:view',
       'MENU',
       'dashboard',
       1
WHERE NOT EXISTS (SELECT 1 FROM ravel_menu WHERE tenant_id = 'demo' AND path = '/dashboard');
INSERT INTO ravel_menu (tenant_id, parent_id, name, path, component, permission, menu_type, icon, sort_order)
SELECT 'demo',
       NULL,
       '企业管理',
       '/tenant',
       'tenant',
       'tenant:manage',
       'MENU',
       'building',
       2
WHERE NOT EXISTS (SELECT 1 FROM ravel_menu WHERE tenant_id = 'demo' AND path = '/tenant');
INSERT INTO ravel_menu (tenant_id, parent_id, name, path, component, permission, menu_type, icon, sort_order)
SELECT 'demo',
       NULL,
       '用户与权限',
       '/access',
       'access',
       'rbac:manage',
       'MENU',
       'shield',
       3
WHERE NOT EXISTS (SELECT 1 FROM ravel_menu WHERE tenant_id = 'demo' AND path = '/access');
INSERT INTO ravel_menu (tenant_id, parent_id, name, path, component, permission, menu_type, icon, sort_order)
SELECT 'demo',
       NULL,
       '产品包',
       '/packages',
       'packages',
       'package:manage',
       'MENU',
       'box',
       4
WHERE NOT EXISTS (SELECT 1 FROM ravel_menu WHERE tenant_id = 'demo' AND path = '/packages');

INSERT INTO ravel_role_menu (tenant_id, role_id, menu_id)
SELECT 'demo', r.id, m.id
FROM ravel_role r
         CROSS JOIN ravel_menu m
WHERE r.tenant_id = 'demo'
  AND r.code = 'PLATFORM_ADMIN'
  AND m.tenant_id = 'demo'
ON CONFLICT DO NOTHING;
INSERT INTO ravel_product_package (code, name, description, price, quota_json)
VALUES ('starter', 'Starter', '适合小型团队的基础套餐', 0, '{
  "users": 10,
  "storageGb": 5,
  "projects": 3
}'::jsonb)
ON CONFLICT (code) DO NOTHING;
INSERT INTO ravel_role_menu (tenant_id, role_id, menu_id)
SELECT 'demo', r.id, m.id
FROM ravel_role r
         CROSS JOIN ravel_menu m
WHERE r.tenant_id = 'demo'
  AND r.code = 'PLATFORM_ADMIN'
  AND m.tenant_id = 'demo'
ON CONFLICT DO NOTHING;
INSERT INTO ravel_product_package (code, name, description, price, quota_json)
VALUES ('growth', 'Growth', '适合成长型企业的标准套餐', 999, '{
  "users": 100,
  "storageGb": 100,
  "projects": 30
}'::jsonb)
ON CONFLICT (code) DO NOTHING;
INSERT INTO ravel_tenant_package (tenant_id, package_id)
SELECT 'demo', id
FROM ravel_product_package
WHERE code = 'starter'
ON CONFLICT (tenant_id) DO NOTHING;


