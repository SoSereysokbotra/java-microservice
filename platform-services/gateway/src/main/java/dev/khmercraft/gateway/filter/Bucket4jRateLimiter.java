package dev.khmercraft.gateway.filter;

import dev.khmercraft.gateway.config.GatewayProperties;
import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.BucketConfiguration;
import io.github.bucket4j.ConsumptionProbe;
import io.github.bucket4j.distributed.AsyncBucketProxy;
import io.github.bucket4j.distributed.proxy.AsyncProxyManager;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import org.springframework.cloud.gateway.filter.ratelimit.RateLimiter;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

@Component("gatewayGlobalRateLimiter")
@Primary
public class Bucket4jRateLimiter implements RateLimiter<Bucket4jRateLimiter.Config> {

    private final AsyncProxyManager<String> distributedBuckets;
    private final GatewayProperties properties;
    private final BucketConfiguration distributedConfiguration;
    private final ConcurrentMap<String, Bucket> localFallbackBuckets = new ConcurrentHashMap<>();

    public Bucket4jRateLimiter(AsyncProxyManager<String> distributedBuckets, GatewayProperties properties) {
        this.distributedBuckets = distributedBuckets;
        this.properties = properties;
        this.distributedConfiguration = BucketConfiguration.builder()
                .addLimit(limit -> limit.capacity(properties.getGlobalRateLimit())
                        .refillGreedy(properties.getGlobalRateLimit(), properties.getGlobalRateWindow()))
                .build();
    }

    @Override
    public Mono<Response> isAllowed(String routeId, String id) {
        AsyncBucketProxy bucket = distributedBuckets.getProxy(
                "khmercraft:gateway:rate:" + routeId + ":" + id,
                () -> CompletableFuture.completedFuture(distributedConfiguration));
        return Mono.fromFuture(bucket.tryConsumeAndReturnRemaining(1))
                .map(this::toResponse)
                .onErrorResume(error -> Mono.fromSupplier(() -> fallback(id)));
    }

    @Override
    public Map<String, Config> getConfig() {
        return Map.of();
    }

    @Override
    public Class<Config> getConfigClass() {
        return Config.class;
    }

    @Override
    public Config newConfig() {
        return new Config();
    }

    private Response toResponse(ConsumptionProbe probe) {
        if (probe.isConsumed()) {
            return new Response(true, Map.of());
        }
        long retryAfter = Math.max(1, (probe.getNanosToWaitForRefill() + 999_999_999L) / 1_000_000_000L);
        return new Response(false, Map.of("Retry-After", Long.toString(retryAfter)));
    }

    private Response fallback(String id) {
        if (localFallbackBuckets.size() >= 10_000) {
            localFallbackBuckets.clear();
        }
        Bucket bucket = localFallbackBuckets.computeIfAbsent(id, ignored -> Bucket.builder()
                .addLimit(Bandwidth.builder()
                        .capacity(properties.getFallbackRateLimit())
                        .refillGreedy(properties.getFallbackRateLimit(), properties.getFallbackRateWindow())
                        .build())
                .build());
        long retryAfter = Math.max(1, properties.getFallbackRateWindow().toSeconds());
        return bucket.tryConsume(1)
                ? new Response(true, Map.of())
                : new Response(false, Map.of("Retry-After", Long.toString(retryAfter)));
    }

    public static class Config {}
}
