UPDATE ravel_product_package
SET quota_json = quota_json || '{
  "apiCalls": 10000
}'::jsonb
WHERE code = 'starter'
  AND NOT (quota_json ? 'apiCalls');

UPDATE ravel_product_package
SET quota_json = quota_json || '{
  "apiCalls": 1000000
}'::jsonb
WHERE code = 'growth'
  AND NOT (quota_json ? 'apiCalls');

CREATE INDEX IF NOT EXISTS idx_ravel_quota_usage_tenant_code
    ON ravel_tenant_quota_usage (tenant_id, quota_code);
