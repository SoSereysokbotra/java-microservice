package dev.khmercraft.messaging.outbox;

import static org.assertj.core.api.Assertions.assertThat;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;

class OutboxBacklogMetricsTest {

    @Test
    void exposesPendingRowCountTaggedByOwningService() {
        SimpleMeterRegistry registry = new SimpleMeterRegistry();

        new OutboxBacklogMetrics(() -> 17L, "order-service").bindTo(registry);

        assertThat(registry.get("outbox_unpublished_total").gauge().getId().getTag("service")).isEqualTo("order-service");
        assertThat(registry.get("outbox_unpublished_total").gauge().value()).isEqualTo(17.0);
    }
}
