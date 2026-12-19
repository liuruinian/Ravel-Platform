-- The grant version lives on the owner even when the last route is revoked.
ALTER TABLE apisix_ak_custom_binds
    ADD COLUMN grant_version BIGINT NOT NULL DEFAULT 0 CHECK (grant_version >= 0),
    ADD CONSTRAINT uk_api_key_scope UNIQUE (tenant_id, id);
ALTER TABLE ravel_api_key_route_grant ADD CONSTRAINT fk_api_key_grant_scope
    FOREIGN KEY (tenant_id, api_key_id) REFERENCES apisix_ak_custom_binds (tenant_id, id);

-- A single read snapshot for queries and gateway projections, without credential material.
CREATE VIEW ravel_api_key_state AS
SELECT k.id, k.tenant_id, k.customer_code, k.customer_name, k.customer_type, k.contact_person,
       k.contact_phone, k.contact_email, k.region, k.remark, k.app_key, k.user_id, u.username,
       k.status, k.bind_status, k.bind_by, k.bind_time, k.unbind_time, k.del_flag, k.version, k.grant_version,
       coalesce(t.status = 'ACTIVE' AND t.deleted_at IS NULL, false) AS tenant_active,
       coalesce(u.status = 'ACTIVE' AND u.deleted_at IS NULL, false) AS user_active,
       coalesce(s.status = 'ACTIVE' AND s.deleted_at IS NULL AND s.starts_at <= CURRENT_TIMESTAMP
                AND (s.expires_at IS NULL OR s.expires_at > CURRENT_TIMESTAMP)
                AND p.status = 'ACTIVE', false) AS subscription_active,
       (SELECT count(*) FROM ravel_api_key_route_grant g JOIN ravel_api_route_catalog r ON r.id = g.route_id
         WHERE g.api_key_id = k.id AND g.tenant_id = k.tenant_id AND g.status = 'ACTIVE' AND g.del_flag = '0'
           AND r.status = 'ACTIVE' AND r.del_flag = '0') AS route_count
  FROM apisix_ak_custom_binds k
  LEFT JOIN ravel_tenant t ON t.id = k.tenant_id
  LEFT JOIN ravel_user u ON u.tenant_id = k.tenant_id AND u.id = k.user_id
  LEFT JOIN ravel_tenant_package s ON s.tenant_id = k.tenant_id
  LEFT JOIN ravel_product_package p ON s.package_id = p.id;

-- Sequence ordering avoids ties during batched updates within a single transaction.
ALTER TABLE ravel_outbox_event ADD COLUMN event_sequence BIGSERIAL;
CREATE INDEX idx_gateway_latest ON ravel_outbox_event (aggregate_type, aggregate_id, event_sequence DESC);
CREATE VIEW ravel_gateway_sync_state AS
SELECT DISTINCT ON (e.aggregate_type, e.aggregate_id)
       e.aggregate_type, e.aggregate_id, e.id AS event_id, e.tenant_id, e.event_sequence,
       CASE e.status WHEN 'PUBLISHED' THEN 'SUCCEEDED' WHEN 'NEW' THEN 'PENDING'
            WHEN 'PUBLISHING' THEN 'RUNNING' ELSE e.status END AS sync_status,
       e.retry_count, e.last_error, e.published_at, e.next_retry_at
  FROM ravel_outbox_event e
 WHERE e.aggregate_type IN ('ApiKey', 'ApiRoute')
 ORDER BY e.aggregate_type, e.aggregate_id, e.event_sequence DESC;

-- Issue the seeded permissions through the same RBAC joins used by ravel-auth.
INSERT INTO ravel_role_permission (tenant_id, role_id, permission_id)
SELECT r.tenant_id, r.id, p.id FROM ravel_role r
JOIN ravel_permission p ON p.tenant_id = r.tenant_id
WHERE (p.permission_code IN ('api-key:read','api-key:create','api-key:update','api-key:bind',
                             'api-key:rotate','api-key:delete','api-key:authorize','api-route:read')
        AND r.tenant_id = 'demo' AND r.code = 'TENANT_ADMIN')
   OR (p.permission_code IN ('api-key:read','api-key:create','api-key:update','api-key:bind',
                             'api-key:rotate','api-key:delete','api-key:authorize','api-route:read',
                             'api-route:sync','api-gateway-sync:manage')
        AND r.tenant_id = 'platform' AND r.code = 'PLATFORM_ADMIN')
ON CONFLICT DO NOTHING;

INSERT INTO ravel_role_menu (tenant_id, role_id, menu_id)
SELECT r.tenant_id, r.id, m.id FROM ravel_role r
JOIN ravel_menu m ON m.tenant_id = r.tenant_id
WHERE r.tenant_id = 'demo' AND r.code = 'TENANT_ADMIN' AND m.path IN ('/api-keys', '/api-routes')
ON CONFLICT DO NOTHING;
