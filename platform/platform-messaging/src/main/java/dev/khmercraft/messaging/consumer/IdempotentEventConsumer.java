package dev.khmercraft.messaging.consumer;

import dev.khmercraft.messaging.EventEnvelope;
import dev.khmercraft.messaging.EventJson;
import java.util.Objects;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Base class for every event consumer (EVENT_AND_SAGA_DESIGN §4).
 *
 * <pre>{@code
 * @Component
 * class OrderEventsConsumer extends IdempotentEventConsumer {
 *     @RabbitListener(queues = "notification.order-events")
 *     void onMessage(Message message) { consume(message); }
 *     protected boolean supports(String type) { return type.equals("order.placed.v1"); }
 *     protected void handle(EventEnvelope event) { ... event.dataAs(OrderPlacedV1.class) ... }
 * }
 * }</pre>
 *
 * <ul>
 *   <li>Unreadable envelope → {@link dev.khmercraft.messaging.MalformedEventException}; the container
 *       dead-letters it without retrying.
 *   <li>Unknown {@code type} → logged at INFO and acknowledged; never a crash.
 *   <li>Known type → {@code processed_events} claim and {@link #handle} in <b>one</b> local
 *       transaction: a duplicate is a no-op, and a failure rolls back the claim so the retry can
 *       process it. The container acknowledges only after this method returns, i.e. after commit.
 * </ul>
 */
public abstract class IdempotentEventConsumer {

    private static final Pattern CONSUMER_GROUP = Pattern.compile("^[a-z][a-z0-9-]*(\\.[a-z0-9-]+)*$");

    private final Logger log = LoggerFactory.getLogger(getClass());
    private final String consumerGroup;
    private final ProcessedEvents processedEvents;
    private final TransactionTemplate transactionTemplate;

    /**
     * @param consumerGroup stable de-duplication scope, conventionally the queue name, e.g.
     *     {@code notification.order-events}; changing it reprocesses history
     */
    protected IdempotentEventConsumer(
            String consumerGroup, ProcessedEvents processedEvents, PlatformTransactionManager transactionManager) {
        if (consumerGroup == null || consumerGroup.length() > 120 || !CONSUMER_GROUP.matcher(consumerGroup).matches()) {
            throw new IllegalArgumentException("consumerGroup must be a lower-case dotted name of at most 120 chars");
        }
        this.consumerGroup = consumerGroup;
        this.processedEvents = Objects.requireNonNull(processedEvents, "processedEvents must not be null");
        this.transactionTemplate = new TransactionTemplate(
                Objects.requireNonNull(transactionManager, "transactionManager must not be null"));
    }

    /** Entry point for the service's {@code @RabbitListener} method. */
    public final void consume(Message message) {
        EventEnvelope event = EventJson.readEnvelope(message.getBody());
        if (!supports(event.type())) {
            log.info("Skipping event {} of unhandled type {}", event.id(), event.type());
            return;
        }
        Boolean handled = transactionTemplate.execute(status -> {
            if (!processedEvents.claim(consumerGroup, event.id())) {
                return false;
            }
            handle(event);
            return true;
        });
        if (Boolean.TRUE.equals(handled)) {
            log.debug("Processed event {} ({}) in {}", event.id(), event.type(), consumerGroup);
        } else {
            log.debug("Duplicate event {} ({}) ignored in {}", event.id(), event.type(), consumerGroup);
        }
    }

    public final String consumerGroup() {
        return consumerGroup;
    }

    /** Event types this consumer handles; everything else is skipped. */
    protected abstract boolean supports(String type);

    /**
     * Applies the event through the owning service's application layer. Runs inside the
     * de-duplication transaction; outbox writes made here commit atomically with the claim.
     */
    protected abstract void handle(EventEnvelope event);
}
