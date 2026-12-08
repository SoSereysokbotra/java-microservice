package dev.khmercraft.messaging.consumer;

import java.util.Objects;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/** {@code processed_events(consumer_group, event_id)} de-duplication (A-8). */
public final class ProcessedEvents {

    private static final String CLAIM = """
            INSERT INTO processed_events (consumer_group, event_id)
            VALUES (?, ?)
            ON CONFLICT (consumer_group, event_id) DO NOTHING
            """;

    private final JdbcTemplate jdbcTemplate;

    public ProcessedEvents(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = Objects.requireNonNull(jdbcTemplate, "jdbcTemplate must not be null");
    }

    /**
     * Claims {@code eventId} for {@code consumerGroup} in the current transaction. Returns
     * {@code false} for a duplicate. A concurrent duplicate waits on the first claim's row lock, so
     * it sees the outcome; if the first transaction rolls back, the claim is released with it.
     */
    public boolean claim(String consumerGroup, UUID eventId) {
        Objects.requireNonNull(consumerGroup, "consumerGroup must not be null");
        Objects.requireNonNull(eventId, "eventId must not be null");
        if (!TransactionSynchronizationManager.isActualTransactionActive()) {
            throw new IllegalStateException("ProcessedEvents.claim must run inside the consumer's transaction");
        }
        return jdbcTemplate.update(CLAIM, consumerGroup, eventId) == 1;
    }
}
