package dev.khmercraft.messaging.outbox;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class OutboxUnitTest {

    private static final UUID ID = UUID.randomUUID();

    @Test
    void messageRequiresLowerCaseAggregateAndVersionedType() {
        assertThat(OutboxMessage.of("order", ID, "order.placed.v1", Map.of("orderId", ID)).idempotencyKey()).isNull();
        assertThatThrownBy(() -> OutboxMessage.of("Order", ID, "order.placed.v1", Map.of()))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> OutboxMessage.of("order", ID, "OrderPlaced", Map.of()))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new OutboxMessage("order", ID, "order.placed.v1", Map.of(), " "))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> OutboxMessage.of("order", null, "order.placed.v1", Map.of()))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void relayBacksOffExponentiallyUpTo30Seconds() {
        assertThat(OutboxRelayScheduler.backoff(1)).isEqualTo(Duration.ofSeconds(1));
        assertThat(OutboxRelayScheduler.backoff(2)).isEqualTo(Duration.ofSeconds(2));
        assertThat(OutboxRelayScheduler.backoff(5)).isEqualTo(Duration.ofSeconds(16));
        assertThat(OutboxRelayScheduler.backoff(6)).isEqualTo(Duration.ofSeconds(30));
        assertThat(OutboxRelayScheduler.backoff(50)).isEqualTo(Duration.ofSeconds(30));
    }
}
