-- Platform-owned shared tables, created in every service schema (spec §21.2, DATA_MODEL.md §4).
-- Shipped by platform-messaging; services add classpath:db/platform to spring.flyway.locations and
-- number their own migrations from V2. This file is applied migration V1 everywhere: never edit it
-- (A-13). Changes to these tables are new forward-only migrations.

-- Transactional outbox (§21.2, verbatim). Written in the same transaction as the state change (A-14).
CREATE TABLE outbox_events (
    id              UUID PRIMARY KEY,
    aggregate_type  VARCHAR(80)  NOT NULL,
    aggregate_id    UUID         NOT NULL,
    event_type      VARCHAR(120) NOT NULL,
    event_version   INT          NOT NULL DEFAULT 1,
    payload         JSONB        NOT NULL,
    headers         JSONB        NOT NULL DEFAULT '{}',
    occurred_at     TIMESTAMPTZ  NOT NULL DEFAULT now(),
    published_at    TIMESTAMPTZ,
    attempts        INT          NOT NULL DEFAULT 0,
    last_error      TEXT
);
-- Relay backlog scan: unpublished rows, oldest first.
CREATE INDEX ix_outbox_unpublished ON outbox_events (occurred_at)
    WHERE published_at IS NULL;
-- Retention purge: published rows older than 7 days (DATA_MODEL.md §8).
CREATE INDEX ix_outbox_published ON outbox_events (published_at)
    WHERE published_at IS NOT NULL;

-- HTTP Idempotency-Key store (§21.2, verbatim; A-8). Used by the phases that honour Idempotency-Key.
CREATE TABLE idempotency_keys (
    key             VARCHAR(120) PRIMARY KEY,
    user_id         UUID,
    endpoint        VARCHAR(200) NOT NULL,
    request_hash    CHAR(64)     NOT NULL,
    response_status INT,
    response_body   JSONB,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    expires_at      TIMESTAMPTZ  NOT NULL
);
CREATE INDEX ix_idempotency_expiry ON idempotency_keys (expires_at);

-- Consumer de-duplication. §21.2 prose: "(consumer_group, event_id)"; supersedes the event_id-only
-- sketch in §6.2 so two consumer groups in one service can each process the same event (Q-31).
CREATE TABLE processed_events (
    consumer_group  VARCHAR(120) NOT NULL,
    event_id        UUID         NOT NULL,
    processed_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    PRIMARY KEY (consumer_group, event_id)
);
-- Retention purge: rows older than 30 days (DATA_MODEL.md §8).
CREATE INDEX ix_processed_events_processed_at ON processed_events (processed_at);
