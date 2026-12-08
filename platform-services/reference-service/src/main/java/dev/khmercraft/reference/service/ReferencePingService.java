package dev.khmercraft.reference.service;

import dev.khmercraft.common.domain.IdGenerator;
import dev.khmercraft.messaging.outbox.Outbox;
import dev.khmercraft.messaging.outbox.OutboxMessage;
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

    public ReferencePingService(JdbcTemplate jdbcTemplate, Outbox outbox, IdGenerator idGenerator, Clock clock) {
        this.jdbcTemplate = jdbcTemplate;
        this.outbox = outbox;
        this.idGenerator = idGenerator;
        this.clock = clock;
    }

    @Transactional
    public PingResult ping() {
        UUID id = idGenerator.nextId();
        Instant occurredAt = clock.instant();
        jdbcTemplate.update("INSERT INTO reference_pings (id, occurred_at) VALUES (?, ?)", id, Timestamp.from(occurredAt));
        outbox.append(new OutboxMessage(
                "reference-ping", id, "platform.reference.pinged.v1", new Pinged(id, occurredAt), "reference-ping:" + id));
        return new PingResult(id, occurredAt);
    }

    public record Pinged(UUID id, Instant occurredAt) {}

    public record PingResult(UUID id, Instant occurredAt) {}
}
