package dev.khmercraft.messaging.outbox;

import dev.khmercraft.common.domain.IdGenerator;
import dev.khmercraft.messaging.EventJson;
import dev.khmercraft.messaging.EventTypes;
import dev.khmercraft.messaging.Traceparent;
import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * Appends events to {@code outbox_events} inside the caller's business transaction (A-14). The
 * row commits or rolls back with the state change; the {@link OutboxRelay} publishes it after
 * commit. Never publish to the broker directly from a business transaction.
 */
public final class Outbox {

    static final String HEADER_SOURCE = "source";
    static final String HEADER_TRACEPARENT = "traceparent";
    static final String HEADER_IDEMPOTENCY_KEY = "idempotencyKey";

    private static final String INSERT = """
            INSERT INTO outbox_events
                (id, aggregate_type, aggregate_id, event_type, event_version, payload, headers, occurred_at)
            VALUES (?, ?, ?, ?, ?, CAST(? AS JSONB), CAST(? AS JSONB), ?)
            """;

    private final JdbcTemplate jdbcTemplate;
    private final IdGenerator idGenerator;
    private final Clock clock;
    private final Traceparent.Provider traceparentProvider;
    private final String source;

    public Outbox(
            JdbcTemplate jdbcTemplate,
            IdGenerator idGenerator,
            Clock clock,
            Traceparent.Provider traceparentProvider,
            String source) {
        this.jdbcTemplate = Objects.requireNonNull(jdbcTemplate, "jdbcTemplate must not be null");
        this.idGenerator = Objects.requireNonNull(idGenerator, "idGenerator must not be null");
        this.clock = Objects.requireNonNull(clock, "clock must not be null");
        this.traceparentProvider = Objects.requireNonNull(traceparentProvider, "traceparentProvider must not be null");
        if (source == null || source.isBlank()) {
            throw new IllegalArgumentException("source (spring.application.name) must be set");
        }
        this.source = source;
    }

    /**
     * Writes one event row in the current transaction.
     *
     * @return the event id (the envelope {@code id})
     * @throws IllegalStateException when called outside a transaction
     */
    public UUID append(OutboxMessage message) {
        Objects.requireNonNull(message, "message must not be null");
        if (!TransactionSynchronizationManager.isActualTransactionActive()) {
            throw new IllegalStateException("Outbox.append must run inside the business transaction (A-14)");
        }
        UUID id = idGenerator.nextId();
        Instant occurredAt = clock.instant().truncatedTo(ChronoUnit.MILLIS);
        String payload = EventJson.write(EventJson.toData(message.data()));

        Map<String, String> headers = new LinkedHashMap<>();
        headers.put(HEADER_SOURCE, source);
        traceparentProvider.current()
                .filter(Traceparent::isValid)
                .ifPresent(traceparent -> headers.put(HEADER_TRACEPARENT, traceparent));
        if (message.idempotencyKey() != null) {
            headers.put(HEADER_IDEMPOTENCY_KEY, message.idempotencyKey());
        }

        jdbcTemplate.update(INSERT,
                id,
                message.aggregateType(),
                message.aggregateId(),
                message.type(),
                EventTypes.versionOf(message.type()),
                payload,
                EventJson.write(headers),
                OffsetDateTime.ofInstant(occurredAt, ZoneOffset.UTC));
        return id;
    }
}
