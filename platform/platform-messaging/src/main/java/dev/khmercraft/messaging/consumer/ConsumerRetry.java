package dev.khmercraft.messaging.consumer;

import dev.khmercraft.messaging.MalformedEventException;
import java.time.Duration;
import java.util.Map;
import org.aopalliance.intercept.MethodInterceptor;
import org.springframework.amqp.rabbit.config.RetryInterceptorBuilder;
import org.springframework.amqp.rabbit.retry.MessageRecoverer;
import org.springframework.retry.backoff.ExponentialBackOffPolicy;
import org.springframework.retry.policy.SimpleRetryPolicy;
import org.springframework.retry.support.RetryTemplate;

/**
 * Bounded consumer retry (ENGINEERING_STANDARDS §7): 5 attempts with exponential backoff
 * (0.5 s, 1 s, 2 s, 4 s), then the recoverer dead-letters. A {@link MalformedEventException} is not
 * retried because retrying cannot fix it.
 */
public final class ConsumerRetry {

    public static final int MAX_ATTEMPTS = 5;
    static final Duration INITIAL_BACKOFF = Duration.ofMillis(500);
    static final double MULTIPLIER = 2.0;
    static final Duration MAX_BACKOFF = Duration.ofSeconds(5);

    private ConsumerRetry() {
    }

    public static MethodInterceptor interceptor(MessageRecoverer recoverer) {
        RetryTemplate retryTemplate = new RetryTemplate();
        retryTemplate.setRetryPolicy(new SimpleRetryPolicy(
                MAX_ATTEMPTS, Map.of(MalformedEventException.class, false), true, true));
        ExponentialBackOffPolicy backOff = new ExponentialBackOffPolicy();
        backOff.setInitialInterval(INITIAL_BACKOFF.toMillis());
        backOff.setMultiplier(MULTIPLIER);
        backOff.setMaxInterval(MAX_BACKOFF.toMillis());
        retryTemplate.setBackOffPolicy(backOff);
        return RetryInterceptorBuilder.stateless()
                .retryOperations(retryTemplate)
                .recoverer(recoverer)
                .build();
    }
}
