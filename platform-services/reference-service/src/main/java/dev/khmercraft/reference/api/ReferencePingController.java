package dev.khmercraft.reference.api;

import dev.khmercraft.reference.service.ReferencePingService;
import java.time.Instant;
import java.util.UUID;
import io.micrometer.tracing.Span;
import io.micrometer.tracing.Tracer;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/reference")
public class ReferencePingController {

    private final ReferencePingService service;
    private final Tracer tracer;

    public ReferencePingController(ReferencePingService service, Tracer tracer) {
        this.service = service;
        this.tracer = tracer;
    }

    @PostMapping("/ping")
    public ResponseEntity<PingResponse> ping() {
        ReferencePingService.PingResult result = service.ping();
        Span currentSpan = tracer.currentSpan();
        String traceId = currentSpan == null ? null : currentSpan.context().traceId();
        return ResponseEntity.ok(new PingResponse(result.id(), "pong", result.occurredAt(), traceId));
    }

    public record PingResponse(UUID id, String message, Instant occurredAt, String traceId) {}
}
