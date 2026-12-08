package dev.khmercraft.messaging.outbox;

import com.fasterxml.jackson.databind.JsonNode;
import dev.khmercraft.messaging.EventEnvelope;
import dev.khmercraft.messaging.EventJson;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Publishes committed outbox rows, oldest first, in batches.
 *
 * <p>Each batch runs in one transaction that locks its rows with {@code FOR UPDATE SKIP LOCKED},
 * so several relay instances never publish the same row concurrently. A row is marked
 * {@code published_at} only after a broker confirm; a failure increments {@code attempts} and records
 * {@code last_error}, and the row is retried in a later batch. If the process dies after publishing
 * but before commit, the batch is republished: delivery is at-least-once with stable event ids, and
 * consumers de-duplicate on {@code id} (A-8, A-14).
 */
public final class OutboxRelay {

    public static final int BATCH_SIZE = 100;
    static final int MAX_ERROR_LENGTH = 500;

    private static final Logger log = LoggerFactory.getLogger(OutboxRelay.class);

    private static final String SELECT_BATCH = """
            SELECT id, aggregate_type, aggregate_id, event_type, event_version,
                   payload::text AS payload, headers::text AS headers, occurred_at
              FROM outbox_events
             WHERE published_at IS NULL
             ORDER BY occurred_at, id
             LIMIT ?
               FOR UPDATE SKIP LOCKED
            """;
    private static final String MARK_PUBLISHED =
            "UPDATE outbox_events SET published_at = ?, last_error = NULL WHERE id = ?";
    private static final String MARK_FAILED =
            "UPDATE outbox_events SET attempts = attempts + 1, last_error = ? WHERE id = ?";
    private static final String COUNT_PENDING =
            "SELECT count(*) FROM outbox_events WHERE published_at IS NULL";

    private final JdbcTemplate jdbcTemplate;
    private final TransactionTemplate transactionTemplate;
    private final OutboxPublisher publisher;
    private final Clock clock;

    public OutboxRelay(
            JdbcTemplate jdbcTemplate, TransactionTemplate transactionTemplate, OutboxPublisher publisher, Clock clock) {
        this.jdbcTemplate = Objects.requireNonNull(jdbcTemplate, "jdbcTemplate must not be null");
        this.transactionTemplate = Objects.requireNonNull(transactionTemplate, "transactionTemplate must not be null");
        this.publisher = Objects.requireNonNull(publisher, "publisher must not be null");
        this.clock = Objects.requireNonNull(clock, "clock must not be null");
    }

    /** Publishes at most {@link #BATCH_SIZE} rows in one transaction. */
    public BatchResult relayOnce() {
        BatchResult result = transactionTemplate.execute(status -> relayBatch());
        if (result != null && result.failed() > 0) {
            log.warn("Outbox relay: {} published, {} failed and left for retry", result.published(), result.failed());
        }
        return result;
    }

    /** Rows not yet published; the backlog a stuck relay grows (alerting hook). */
    public long pendingCount() {
        Long count = jdbcTemplate.queryForObject(COUNT_PENDING, Long.class);
        return count == null ? 0 : count;
    }

    private BatchResult relayBatch() {
        List<Row> rows = jdbcTemplate.query(SELECT_BATCH, OutboxRelay::mapRow, BATCH_SIZE);
        if (rows.isEmpty()) {
            return new BatchResult(0, 0);
        }
        List<EventEnvelope> envelopes = new ArrayList<>(rows.size());
        int failed = 0;
        for (Row row : rows) {
            try {
                envelopes.add(row.toEnvelope());
            } catch (RuntimeException ex) {
                markFailed(row.id(), "unreadable row: " + ex.getClass().getSimpleName());
                failed++;
            }
        }

        OffsetDateTime publishedAt = OffsetDateTime.now(clock.withZone(ZoneOffset.UTC));
        int published = 0;
        for (OutboxPublisher.Result result : publisher.publish(envelopes)) {
            if (result.confirmed()) {
                jdbcTemplate.update(MARK_PUBLISHED, publishedAt, result.eventId());
                published++;
            } else {
                markFailed(result.eventId(), result.error());
                failed++;
            }
        }
        return new BatchResult(published, failed);
    }

    private void markFailed(UUID id, String error) {
        String safe = error == null ? "unknown" : error;
        jdbcTemplate.update(MARK_FAILED, safe.length() > MAX_ERROR_LENGTH ? safe.substring(0, MAX_ERROR_LENGTH) : safe, id);
    }

    private static Row mapRow(ResultSet rs, int rowNum) throws SQLException {
        return new Row(
                rs.getObject("id", UUID.class),
                rs.getString("aggregate_type"),
                rs.getObject("aggregate_id", UUID.class),
                rs.getString("event_type"),
                rs.getInt("event_version"),
                rs.getString("payload"),
                rs.getString("headers"),
                rs.getObject("occurred_at", OffsetDateTime.class));
    }

    /** Outcome of one batch. */
    public record BatchResult(int published, int failed) {

        public boolean drainedFullBatch() {
            return published + failed >= BATCH_SIZE;
        }
    }

    private record Row(
            UUID id,
            String aggregateType,
            UUID aggregateId,
            String eventType,
            int eventVersion,
            String payload,
            String headers,
            OffsetDateTime occurredAt) {

        EventEnvelope toEnvelope() {
            JsonNode headerNode = EventJson.readTree(headers);
            return new EventEnvelope(
                    id,
                    eventType,
                    text(headerNode, Outbox.HEADER_SOURCE),
                    aggregateType + "/" + aggregateId,
                    occurredAt.toInstant(),
                    text(headerNode, Outbox.HEADER_TRACEPARENT),
                    text(headerNode, Outbox.HEADER_IDEMPOTENCY_KEY),
                    eventVersion,
                    EventJson.readTree(payload));
        }

        private static String text(JsonNode node, String field) {
            JsonNode value = node.get(field);
            return value == null || value.isNull() ? null : value.asText();
        }
    }
}
