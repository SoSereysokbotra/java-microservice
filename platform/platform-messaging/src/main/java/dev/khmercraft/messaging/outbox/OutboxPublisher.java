package dev.khmercraft.messaging.outbox;

import dev.khmercraft.messaging.EventEnvelope;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/** Broker adapter used by the relay (D1: only this layer knows the broker). */
public interface OutboxPublisher {

    /**
     * Publishes the envelopes in order and reports, per envelope, whether the broker confirmed it.
     * Must not throw for a single failed envelope.
     */
    List<Result> publish(List<EventEnvelope> envelopes);

    /** Outcome for one envelope; {@code error} is a short, payload-free description. */
    record Result(UUID eventId, boolean confirmed, String error) {

        public Result {
            Objects.requireNonNull(eventId, "eventId must not be null");
        }

        public static Result confirmed(UUID eventId) {
            return new Result(eventId, true, null);
        }

        public static Result failed(UUID eventId, String error) {
            return new Result(eventId, false, error);
        }
    }
}
