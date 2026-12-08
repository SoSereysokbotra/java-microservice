package dev.khmercraft.messaging.consumer;

import dev.khmercraft.messaging.EventTopology;
import java.time.Clock;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.rabbit.retry.MessageRecoverer;
import org.springframework.amqp.rabbit.support.ListenerExecutionFailedException;

/**
 * After retries are exhausted (or immediately for a malformed message), republishes the original
 * message to {@code kc.dlx} with routing key {@code dlq.<queue>} and the failure reason in headers.
 * Only the exception type is recorded, never its message or stack trace, which can carry payload
 * data (A-16). If the republish fails, the message is rejected and the queue's own dead-letter
 * arguments route it to the same DLQ.
 */
public final class DeadLetterRecoverer implements MessageRecoverer {

    public static final String HEADER_EXCEPTION_TYPE = "x-exception-type";
    public static final String HEADER_ORIGINAL_QUEUE = "x-original-queue";
    public static final String HEADER_FAILED_AT = "x-failed-at";

    private static final Logger log = LoggerFactory.getLogger(DeadLetterRecoverer.class);

    private final RabbitTemplate rabbitTemplate;
    private final Clock clock;

    public DeadLetterRecoverer(RabbitTemplate rabbitTemplate, Clock clock) {
        this.rabbitTemplate = Objects.requireNonNull(rabbitTemplate, "rabbitTemplate must not be null");
        this.clock = Objects.requireNonNull(clock, "clock must not be null");
    }

    @Override
    public void recover(Message message, Throwable cause) {
        MessageProperties properties = message.getMessageProperties();
        String queue = properties.getConsumerQueue();
        String reason = rootCause(cause).getClass().getName();
        if (queue == null) {
            throw new AmqpRejectAndDontRequeueException("Dead-lettering without a consumer queue", cause);
        }
        properties.setHeader(HEADER_EXCEPTION_TYPE, reason);
        properties.setHeader(HEADER_ORIGINAL_QUEUE, queue);
        properties.setHeader(HEADER_FAILED_AT, clock.instant().toString());
        properties.setDeliveryMode(MessageDeliveryMode.PERSISTENT);
        try {
            rabbitTemplate.send(EventTopology.DEAD_LETTER_EXCHANGE, EventTopology.deadLetterQueueName(queue), message);
            log.warn("Event {} ({}) dead-lettered from {}: {}", properties.getMessageId(), properties.getType(), queue, reason);
        } catch (AmqpException ex) {
            throw new AmqpRejectAndDontRequeueException("Republish to DLQ failed; rejecting to queue DLX", ex);
        }
    }

    static Throwable rootCause(Throwable cause) {
        Throwable current = cause;
        while (current instanceof ListenerExecutionFailedException && current.getCause() != null) {
            current = current.getCause();
        }
        return current == null ? new IllegalStateException("unknown") : current;
    }
}
