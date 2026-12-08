package dev.khmercraft.messaging.outbox;

import java.time.Clock;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Objects;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Retention for the shared messaging tables (DATA_MODEL.md §8): published outbox rows after 7 days,
 * {@code processed_events} after 30 days (longer than the DLQ replay window). Unpublished outbox
 * rows are never purged.
 */
public final class MessagingRetention {

    public static final Duration OUTBOX_RETENTION = Duration.ofDays(7);
    public static final Duration PROCESSED_EVENTS_RETENTION = Duration.ofDays(30);

    private final JdbcTemplate jdbcTemplate;
    private final Clock clock;

    public MessagingRetention(JdbcTemplate jdbcTemplate, Clock clock) {
        this.jdbcTemplate = Objects.requireNonNull(jdbcTemplate, "jdbcTemplate must not be null");
        this.clock = Objects.requireNonNull(clock, "clock must not be null");
    }

    /** @return rows deleted from both tables */
    public int purge() {
        OffsetDateTime now = OffsetDateTime.now(clock.withZone(ZoneOffset.UTC));
        int outbox = jdbcTemplate.update(
                "DELETE FROM outbox_events WHERE published_at IS NOT NULL AND published_at < ?",
                now.minus(OUTBOX_RETENTION));
        int processed = jdbcTemplate.update(
                "DELETE FROM processed_events WHERE processed_at < ?",
                now.minus(PROCESSED_EVENTS_RETENTION));
        return outbox + processed;
    }
}
