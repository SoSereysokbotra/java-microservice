package dev.khmercraft.gateway;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import dev.khmercraft.gateway.config.GatewayProperties;
import dev.khmercraft.gateway.filter.Bucket4jRateLimiter;
import io.github.bucket4j.BucketConfiguration;
import io.github.bucket4j.distributed.AsyncBucketProxy;
import io.github.bucket4j.distributed.proxy.AsyncProxyManager;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.Test;

class Bucket4jRateLimiterTest {

    @Test
    void fallsBackToAConservativePerInstanceBucketWhenRedisIsUnavailable() {
        AsyncProxyManager<String> distributed = mock(AsyncProxyManager.class);
        AsyncBucketProxy remoteBucket = mock(AsyncBucketProxy.class);
        when(distributed.getProxy(anyString(), any())).thenReturn(remoteBucket);
        when(remoteBucket.tryConsumeAndReturnRemaining(1L))
                .thenReturn(CompletableFuture.failedFuture(new IllegalStateException("Redis unavailable")));

        GatewayProperties properties = new GatewayProperties();
        properties.setFallbackRateLimit(1);
        properties.setFallbackRateWindow(Duration.ofMinutes(1));
        Bucket4jRateLimiter limiter = new Bucket4jRateLimiter(distributed, properties);

        Bucket4jRateLimiter.Response first = limiter.isAllowed("global", "client").block();
        Bucket4jRateLimiter.Response second = limiter.isAllowed("global", "client").block();

        assertThat(first).isNotNull();
        assertThat(first.isAllowed()).isTrue();
        assertThat(second).isNotNull();
        assertThat(second.isAllowed()).isFalse();
        assertThat(second.getHeaders()).containsKey("Retry-After");
    }
}
