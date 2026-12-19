-- A worker owns a short-lived claim, never a database transaction across HTTP.
ALTER TABLE ravel_outbox_event
    ADD COLUMN claim_token VARCHAR(36),
    ADD COLUMN claimed_at TIMESTAMPTZ;
CREATE UNIQUE INDEX uk_gateway_single_delivery
    ON ravel_outbox_event(aggregate_type,aggregate_id)
    WHERE aggregate_type IN ('ApiKey','ApiRoute') AND status = 'PUBLISHING';
CREATE INDEX idx_outbox_lease ON ravel_outbox_event(claimed_at) WHERE status='PUBLISHING';

-- This is a change detector, never an authorization cache. Current state wins on each delivery.
ALTER TABLE apisix_ak_custom_binds ADD COLUMN watched_access VARCHAR(3);
CREATE VIEW ravel_api_key_watch AS
SELECT id, tenant_id, greatest(version, grant_version) AS desired_version,
       concat(tenant_active::int, subscription_active::int, user_active::int) AS signature
FROM ravel_api_key_state WHERE del_flag='0' AND bind_status=1;
ALTER TABLE ravel_api_gateway_sync_attempt
    ADD CONSTRAINT fk_gateway_outbox_event FOREIGN KEY (outbox_event_id) REFERENCES ravel_outbox_event(id) ON DELETE CASCADE;
