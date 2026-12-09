package dev.khmercraft.reference.service;

import dev.khmercraft.common.domain.IdGenerator;
import dev.khmercraft.messaging.outbox.Outbox;
import dev.khmercraft.messaging.outbox.OutboxMessage;
import io.micrometer.tracing.Span;
import io.micrometer.tracing.Tracer;
import java.time.Clock;
import java.time.Instant;
import java.sql.Timestamp;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReferencePingService {

    private final JdbcTemplate jdbcTemplate;
    private final Outbox outbox;
    private final IdGenerator idGenerator;
    private final Clock clock;
    private final Tracer tracer;

    public ReferencePingService(
            JdbcTemplate jdbcTemplate, Outbox outbox, IdGenerator idGenerator, Clock clock, Tracer tracer) {
        this.jdbcTemplate = jdbcTemplate;
        this.outbox = outbox;
        this.idGenerator = idGenerator;
        this.clock = clock;
        this.tracer = tracer;
    }

    @Transactional
    public PingResult ping() {
        UUID id = idGenerator.nextId();
        Instant occurredAt = clock.instant();
        Span dbSpan = tracer.nextSpan()
                .name("reference.db.insert")
                .tag("db.system", "postgresql")
                .tag("db.operation", "INSERT")
                .tag("db.sql.table", "reference_pings")
                .start();
        try (Tracer.SpanInScope ignored = tracer.withSpan(dbSpan)) {
            jdbcTemplate.update(
                    "INSERT INTO reference_pings (id, occurred_at) VALUES (?, ?)", id, Timestamp.from(occurredAt));
        } finally {
            dbSpan.end();
        }
        outbox.append(new OutboxMessage(
                "reference-ping", id, "platform.reference.pinged.v1", new Pinged(id, occurredAt), "reference-ping:" + id));
        return new PingResult(id, occurredAt);
    }

    public record Pinged(UUID id, Instant occurredAt) {}

    public record PingResult(UUID id, Instant occurredAt) {}
}
