package dev.khmercraft.messaging;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import com.fasterxml.jackson.databind.JsonNode;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * The spec Appendix A envelope carried by every message on {@code kc.events}.
 *
 * @param id UUIDv7; the consumer de-duplication key
 * @param type {@code domain.entity.verb.vN}; also the routing key
 * @param source producing service ({@code spring.application.name})
 * @param subject {@code <aggregateType>/<aggregateId>}
 * @param time when the state change committed its outbox row (UTC)
 * @param traceparent W3C trace context of the originating request; absent when untraced
 * @param idempotencyKey producer-defined business key; absent when not applicable
 * @param version equals the {@code .vN} suffix of {@code type}
 * @param data ids plus the minimal facts needed to react (never a full aggregate snapshot)
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonPropertyOrder({"id", "type", "source", "subject", "time", "traceparent", "idempotencyKey", "version", "data"})
public record EventEnvelope(
        UUID id,
        String type,
        String source,
        String subject,
        Instant time,
        String traceparent,
        String idempotencyKey,
        int version,
        JsonNode data) {

    public EventEnvelope {
        Objects.requireNonNull(id, "id must not be null");
        Objects.requireNonNull(source, "source must not be null");
        Objects.requireNonNull(subject, "subject must not be null");
        Objects.requireNonNull(time, "time must not be null");
        Objects.requireNonNull(data, "data must not be null");
        if (version != EventTypes.versionOf(type)) {
            throw new IllegalArgumentException("version " + version + " does not match type " + type);
        }
        if (source.isBlank() || subject.isBlank()) {
            throw new IllegalArgumentException("source and subject must not be blank");
        }
        if (traceparent != null && !Traceparent.isValid(traceparent)) {
            throw new IllegalArgumentException("traceparent is not W3C trace-context version 00");
        }
        if (!data.isObject()) {
            throw new IllegalArgumentException("data must be a JSON object");
        }
    }

    /** Maps {@link #data()} to the consumer's payload record. */
    public <T> T dataAs(Class<T> payloadType) {
        return EventJson.convert(data, payloadType);
    }
}
