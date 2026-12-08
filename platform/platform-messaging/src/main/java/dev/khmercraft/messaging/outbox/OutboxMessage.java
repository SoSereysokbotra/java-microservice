package dev.khmercraft.messaging.outbox;

import dev.khmercraft.messaging.EventTypes;
import java.util.Objects;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * One domain event to append to the outbox.
 *
 * @param aggregateType lower-case aggregate name, e.g. {@code order}; with the id it forms the envelope {@code subject}
 * @param aggregateId the aggregate's UUIDv7
 * @param type {@code domain.entity.verb.vN}, e.g. {@code order.placed.v1}
 * @param data payload record or map: ids plus minimal facts, serialized by {@link dev.khmercraft.messaging.EventJson}
 * @param idempotencyKey optional business key, e.g. {@code order:<id>:placed}
 */
public record OutboxMessage(String aggregateType, UUID aggregateId, String type, Object data, String idempotencyKey) {

    private static final Pattern AGGREGATE_TYPE = Pattern.compile("^[a-z][a-z0-9-]{0,79}$");

    public OutboxMessage {
        Objects.requireNonNull(aggregateType, "aggregateType must not be null");
        Objects.requireNonNull(aggregateId, "aggregateId must not be null");
        Objects.requireNonNull(data, "data must not be null");
        if (!AGGREGATE_TYPE.matcher(aggregateType).matches()) {
            throw new IllegalArgumentException("aggregateType must be lower-case, e.g. 'order': " + aggregateType);
        }
        if (!EventTypes.isValid(type)) {
            throw new IllegalArgumentException("type must look like domain.entity.verb.v1: " + type);
        }
        if (idempotencyKey != null && (idempotencyKey.isBlank() || idempotencyKey.length() > 200)) {
            throw new IllegalArgumentException("idempotencyKey must be 1-200 characters when present");
        }
    }

    public static OutboxMessage of(String aggregateType, UUID aggregateId, String type, Object data) {
        return new OutboxMessage(aggregateType, aggregateId, type, data, null);
    }
}
