package dev.khmercraft.messaging.config;

import dev.khmercraft.messaging.Traceparent;
import io.micrometer.tracing.Span;
import io.micrometer.tracing.TraceContext;
import io.micrometer.tracing.Tracer;
import java.util.Optional;
import org.springframework.beans.factory.ObjectProvider;

/** Reads the current span from Micrometer Tracing, when a {@link Tracer} bean exists. */
final class MicrometerTraceparentProvider implements Traceparent.Provider {

    private final ObjectProvider<Tracer> tracer;

    MicrometerTraceparentProvider(ObjectProvider<Tracer> tracer) {
        this.tracer = tracer;
    }

    @Override
    public Optional<String> current() {
        Tracer current = tracer.getIfAvailable();
        Span span = current == null ? null : current.currentSpan();
        if (span == null) {
            return Optional.empty();
        }
        TraceContext context = span.context();
        String traceparent = "00-" + context.traceId() + "-" + context.spanId()
                + (Boolean.TRUE.equals(context.sampled()) ? "-01" : "-00");
        return Traceparent.isValid(traceparent) ? Optional.of(traceparent) : Optional.empty();
    }
}
