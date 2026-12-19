-- Rotate authorization labels only when a disabled or withdrawn route returns.
-- Route IDs stay stable. Old consumer labels on an unavailable target cannot regain access.
ALTER TABLE ravel_api_route_catalog ADD COLUMN acl_revision BIGINT NOT NULL DEFAULT 0,
    ADD CONSTRAINT ck_api_route_acl_revision CHECK (acl_revision BETWEEN 0 AND route_version);

CREATE VIEW ravel_api_route_projection AS
SELECT id, route_code, route_version, http_method, uri_pattern, upstream_url, status, del_flag,
       CASE WHEN acl_revision = 0 THEN route_code
            ELSE 'rva-' || right(route_code, 32) || '-' || acl_revision::text END AS acl_label
FROM ravel_api_route_catalog;
COMMENT ON COLUMN ravel_api_route_catalog.acl_revision IS '最近重新启用时的路由版本。普通校准不变，重新启用前的授权标签永久失效。';
