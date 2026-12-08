package dev.khmercraft.messaging.outbox;

import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.binder.MeterBinder;
import java.util.Objects;
import java.util.function.LongSupplier;

/** Exposes the unpublished outbox row count for alerting on a stuck relay. */
public final class OutboxBacklogMetrics implements MeterBinder {

    private final LongSupplier pendingCount;
    private final String service;

    public OutboxBacklogMetrics(LongSupplier pendingCount, String service) {
        this.pendingCount = Objects.requireNonNull(pendingCount, "pendingCount must not be null");
        if (service == null || service.isBlank()) {
            throw new IllegalArgumentException("service must not be blank");
        }
        this.service = service;
    }

    @Override
    public void bindTo(MeterRegistry registry) {
        Gauge.builder("outbox_unpublished_total", pendingCount, LongSupplier::getAsLong)
                .description("Number of outbox events that have not been published")
                .tag("service", service)
                .register(registry);
    }
}
