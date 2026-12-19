-- A source revision also advances on synchronization to fence concurrent downloads.
ALTER TABLE ravel_openapi_source ADD COLUMN revision BIGINT NOT NULL DEFAULT 0 CHECK (revision >= 0),
                                  ADD COLUMN deleted_at TIMESTAMPTZ;

-- Two parameters with different names match the same incoming request.
CREATE UNIQUE INDEX uk_ravel_live_route_pattern ON ravel_api_route_catalog
    (http_method, regexp_replace(uri_pattern, '[{][A-Za-z_][A-Za-z0-9_-]*[}]', '{}', 'g'))
    WHERE status='ACTIVE' AND del_flag='0';

CREATE VIEW ravel_api_route_view AS
SELECT r.id,r.route_code,r.openapi_source_code,r.operation_id,r.http_method,r.uri_pattern,r.service_name,
       r.auth_required,r.acl_enabled,r.status,r.route_version,
       coalesce(s.sync_status,'PENDING') AS sync_status,coalesce(s.retry_count,0) AS retry_count,
       s.last_error, s.published_at AS last_synced_at
FROM ravel_api_route_catalog r LEFT JOIN ravel_gateway_sync_state s
  ON s.aggregate_type='ApiRoute' AND s.aggregate_id=r.id::text
WHERE r.del_flag='0';
