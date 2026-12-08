package dev.khmercraft.messaging.outbox;

import java.time.Duration;
import java.util.Objects;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.ApplicationListener;

/**
 * Drives the relay on one background thread once the application is ready: every 500 ms when idle,
 * immediately while a full batch keeps coming back, and with exponential backoff (up to 30 s) while
 * batches fail. Retention runs hourly on the same thread.
 */
public final class OutboxRelayScheduler implements ApplicationListener<ApplicationReadyEvent>, DisposableBean {

    static final Duration POLL_INTERVAL = Duration.ofMillis(500);
    static final Duration MAX_BACKOFF = Duration.ofSeconds(30);
    static final Duration RETENTION_INTERVAL = Duration.ofHours(1);

    private static final Logger log = LoggerFactory.getLogger(OutboxRelayScheduler.class);

    private final OutboxRelay relay;
    private final MessagingRetention retention;
    private final AtomicBoolean started = new AtomicBoolean();
    private final ScheduledExecutorService executor = Executors.newSingleThreadScheduledExecutor(runnable -> {
        Thread thread = new Thread(runnable, "outbox-relay");
        thread.setDaemon(true);
        return thread;
    });
    private int consecutiveFailures;
    private long nextRetentionAtNanos;

    public OutboxRelayScheduler(OutboxRelay relay, MessagingRetention retention) {
        this.relay = Objects.requireNonNull(relay, "relay must not be null");
        this.retention = Objects.requireNonNull(retention, "retention must not be null");
    }

    @Override
    public void onApplicationEvent(ApplicationReadyEvent event) {
        if (started.compareAndSet(false, true)) {
            nextRetentionAtNanos = System.nanoTime();
            executor.schedule(this::tick, 0, TimeUnit.MILLISECONDS);
        }
    }

    @Override
    public void destroy() {
        executor.shutdownNow();
    }

    private void tick() {
        Duration delay;
        try {
            OutboxRelay.BatchResult result = relay.relayOnce();
            if (result.failed() > 0) {
                delay = backoff(++consecutiveFailures);
            } else {
                consecutiveFailures = 0;
                delay = result.drainedFullBatch() ? Duration.ZERO : POLL_INTERVAL;
            }
        } catch (RuntimeException ex) {
            // Type only: driver/broker messages are not logged verbatim (A-16).
            log.warn("Outbox relay batch failed ({}); backing off", ex.getClass().getSimpleName());
            delay = backoff(++consecutiveFailures);
        }
        runRetentionIfDue();
        if (!executor.isShutdown()) {
            executor.schedule(this::tick, delay.toMillis(), TimeUnit.MILLISECONDS);
        }
    }

    private void runRetentionIfDue() {
        if (System.nanoTime() - nextRetentionAtNanos < 0) {
            return;
        }
        nextRetentionAtNanos = System.nanoTime() + RETENTION_INTERVAL.toNanos();
        try {
            int purged = retention.purge();
            if (purged > 0) {
                log.info("Messaging retention purged {} rows", purged);
            }
        } catch (RuntimeException ex) {
            log.warn("Messaging retention failed ({})", ex.getClass().getSimpleName());
        }
    }

    static Duration backoff(int failures) {
        long millis = POLL_INTERVAL.toMillis() << Math.min(Math.max(failures, 1), 6);
        return Duration.ofMillis(Math.min(millis, MAX_BACKOFF.toMillis()));
    }
}
