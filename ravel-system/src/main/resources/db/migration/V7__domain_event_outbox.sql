CREATE TABLE IF NOT EXISTS ravel_outbox_event
(
    id             VARCHAR(36) PRIMARY KEY,
    tenant_id      VARCHAR(64) REFERENCES ravel_tenant (id),
    aggregate_type VARCHAR(128) NOT NULL,
    aggregate_id   VARCHAR(128) NOT NULL,
    event_type     VARCHAR(256) NOT NULL,
    schema_version INTEGER      NOT NULL DEFAULT 1,
    payload        JSONB        NOT NULL,
    status         VARCHAR(32)  NOT NULL DEFAULT 'NEW',
    retry_count    INTEGER      NOT NULL DEFAULT 0,
    next_retry_at  TIMESTAMPTZ,
    published_at   TIMESTAMPTZ,
    last_error     TEXT,
    occurred_at    TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    constraint ck_ravel_outbox_status
        check (status in ('NEW', 'PUBLISHING', 'PUBLISHED', 'FAILED', 'DEAD'))
);

CREATE INDEX IF NOT EXISTS idx_ravel_outbox_pending
    ON ravel_outbox_event (status, next_retry_at, occurred_at);

CREATE TABLE IF NOT EXISTS ravel_inbox_event
(
    id            UUID PRIMARY KEY      DEFAULT gen_random_uuid(),
    consumer_name VARCHAR(256) NOT NULL,
    event_id      UUID         NOT NULL,
    tenant_id     VARCHAR(64) REFERENCES ravel_tenant (id),
    status        VARCHAR(32)  NOT NULL DEFAULT 'RECEIVED',
    retry_count   INTEGER      NOT NULL DEFAULT 0,
    last_error    TEXT,
    processed_at  TIMESTAMPTZ,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    constraint uk_ravel_inbox_consumer_event unique (consumer_name, event_id),
    constraint ck_ravel_inbox_status
        check (status in ('RECEIVED', 'PROCESSING', 'PROCESSED', 'FAILED', 'DEAD'))
);
