package dev.khmercraft.messaging.outbox;

import dev.khmercraft.messaging.EventEnvelope;
import dev.khmercraft.messaging.EventJson;
import dev.khmercraft.messaging.EventTopology;
import dev.khmercraft.messaging.Traceparent;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

/**
 * Publishes envelopes to {@code kc.events} with routing key = event type, persistent delivery and
 * correlated publisher confirms. One dedicated channel per batch keeps send order. Requires
 * {@code spring.rabbitmq.publisher-confirm-type=correlated}; construction fails otherwise.
 */
public final class RabbitOutboxPublisher implements OutboxPublisher {

    static final Duration CONFIRM_TIMEOUT = Duration.ofSeconds(5);

    private final RabbitTemplate rabbitTemplate;

    public RabbitOutboxPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = Objects.requireNonNull(rabbitTemplate, "rabbitTemplate must not be null");
        if (!rabbitTemplate.getConnectionFactory().isPublisherConfirms()) {
            throw new IllegalStateException(
                    "Outbox relay requires correlated publisher confirms: set spring.rabbitmq.publisher-confirm-type=correlated");
        }
    }

    @Override
    public List<Result> publish(List<EventEnvelope> envelopes) {
        if (envelopes.isEmpty()) {
            return List.of();
        }
        return rabbitTemplate.invoke(operations -> {
            Map<UUID, CorrelationData> pending = new LinkedHashMap<>();
            Map<UUID, Result> results = new LinkedHashMap<>();
            for (EventEnvelope envelope : envelopes) {
                CorrelationData correlation = new CorrelationData(envelope.id().toString());
                try {
                    operations.send(EventTopology.EVENTS_EXCHANGE, envelope.type(), toMessage(envelope), correlation);
                    pending.put(envelope.id(), correlation);
                } catch (AmqpException ex) {
                    results.put(envelope.id(), Result.failed(envelope.id(), "send failed: " + ex.getClass().getSimpleName()));
                }
            }
            long deadline = System.nanoTime() + CONFIRM_TIMEOUT.toNanos();
            pending.forEach((id, correlation) -> results.put(id, awaitConfirm(id, correlation, deadline)));

            List<Result> ordered = new ArrayList<>(envelopes.size());
            envelopes.forEach(envelope -> ordered.add(results.get(envelope.id())));
            return ordered;
        });
    }

    private static Result awaitConfirm(UUID id, CorrelationData correlation, long deadlineNanos) {
        try {
            long remaining = Math.max(0, deadlineNanos - System.nanoTime());
            CorrelationData.Confirm confirm = correlation.getFuture().get(remaining, TimeUnit.NANOSECONDS);
            return confirm.isAck() ? Result.confirmed(id) : Result.failed(id, "broker nack: " + confirm.getReason());
        } catch (TimeoutException ex) {
            return Result.failed(id, "confirm timeout after " + CONFIRM_TIMEOUT.toSeconds() + "s");
        } catch (ExecutionException ex) {
            return Result.failed(id, "confirm failed: " + ex.getCause().getClass().getSimpleName());
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            return Result.failed(id, "interrupted awaiting confirm");
        }
    }

    static Message toMessage(EventEnvelope envelope) {
        MessageProperties properties = new MessageProperties();
        properties.setContentType(MessageProperties.CONTENT_TYPE_JSON);
        properties.setContentEncoding("UTF-8");
        properties.setDeliveryMode(MessageDeliveryMode.PERSISTENT);
        properties.setMessageId(envelope.id().toString());
        properties.setType(envelope.type());
        properties.setAppId(envelope.source());
        properties.setTimestamp(Date.from(envelope.time()));
        if (envelope.traceparent() != null) {
            properties.setHeader(Traceparent.HEADER, envelope.traceparent());
        }
        return new Message(EventJson.writeBytes(envelope), properties);
    }
}
