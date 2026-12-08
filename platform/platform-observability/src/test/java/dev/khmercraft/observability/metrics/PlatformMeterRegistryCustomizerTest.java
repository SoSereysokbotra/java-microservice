package dev.khmercraft.observability.metrics;

import static org.assertj.core.api.Assertions.assertThat;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;

class PlatformMeterRegistryCustomizerTest {

    @Test
    void appliesRequiredLowCardinalityTagsToMeters() {
        SimpleMeterRegistry registry = new SimpleMeterRegistry();

        new PlatformMeterRegistryCustomizer("catalog", "1.2.3", "test", "catalog-1")
                .customize(registry);
        registry.counter("probe");

        assertThat(registry.get("probe").counter().getId().getTag("service")).isEqualTo("catalog");
        assertThat(registry.get("probe").counter().getId().getTag("version")).isEqualTo("1.2.3");
        assertThat(registry.get("probe").counter().getId().getTag("environment")).isEqualTo("test");
        assertThat(registry.get("probe").counter().getId().getTag("instance")).isEqualTo("catalog-1");
    }
}
