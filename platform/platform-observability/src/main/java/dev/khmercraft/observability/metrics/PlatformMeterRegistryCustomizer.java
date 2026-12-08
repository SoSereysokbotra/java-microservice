package dev.khmercraft.observability.metrics;

import java.util.Objects;
import org.springframework.boot.actuate.autoconfigure.metrics.MeterRegistryCustomizer;
import io.micrometer.core.instrument.MeterRegistry;

/** Adds the required low-cardinality platform tags to every meter registry. */
public final class PlatformMeterRegistryCustomizer implements MeterRegistryCustomizer<MeterRegistry> {

    private final String service;
    private final String version;
    private final String environment;
    private final String instance;

    public PlatformMeterRegistryCustomizer(String service, String version, String environment, String instance) {
        this.service = requireTag("service", service);
        this.version = requireTag("version", version);
        this.environment = requireTag("environment", environment);
        this.instance = requireTag("instance", instance);
    }

    @Override
    public void customize(MeterRegistry registry) {
        registry.config().commonTags(
                "service", service,
                "version", version,
                "environment", environment,
                "instance", instance);
    }

    private static String requireTag(String name, String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(name + " meter tag must not be blank");
        }
        return Objects.requireNonNull(value);
    }
}
