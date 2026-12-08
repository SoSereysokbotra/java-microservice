package dev.khmercraft.messaging;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Declarable;
import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;

/**
 * Broker names (ADR-0001): topic exchange {@code kc.events} (routing key = event type), dead-letter
 * exchange {@code kc.dlx}, and one {@code dlq.<queue>} per consumer queue.
 */
public final class EventTopology {

    public static final String EVENTS_EXCHANGE = "kc.events";
    public static final String DEAD_LETTER_EXCHANGE = "kc.dlx";
    public static final String DEAD_LETTER_PREFIX = "dlq.";

    private static final Pattern QUEUE_NAME = Pattern.compile("^[a-z][a-z0-9-]*(\\.[a-z0-9-]+)+$");

    private EventTopology() {
    }

    public static String deadLetterQueueName(String queue) {
        requireQueueName(queue);
        return DEAD_LETTER_PREFIX + queue;
    }

    /**
     * A durable consumer queue bound to {@code kc.events} for the given event types or topic patterns
     * (e.g. {@code order.placed.v1}, {@code order.#}), with its dead-letter queue bound to
     * {@code kc.dlx}. Declare the result as a bean; RabbitAdmin creates it on connect.
     *
     * @param queue {@code <service>.<purpose>}, e.g. {@code notification.order-events}
     */
    public static Declarables consumerQueue(String queue, String... bindingKeys) {
        requireQueueName(queue);
        Objects.requireNonNull(bindingKeys, "bindingKeys must not be null");
        if (bindingKeys.length == 0) {
            throw new IllegalArgumentException("A consumer queue needs at least one binding key");
        }
        String deadLetterQueue = deadLetterQueueName(queue);
        Queue main = QueueBuilder.durable(queue)
                .deadLetterExchange(DEAD_LETTER_EXCHANGE)
                .deadLetterRoutingKey(deadLetterQueue)
                .build();
        Queue dead = QueueBuilder.durable(deadLetterQueue).build();
        TopicExchange events = eventsExchange();
        TopicExchange deadLetters = deadLetterExchange();

        List<Declarable> declarables = new ArrayList<>();
        declarables.add(main);
        declarables.add(dead);
        for (String key : bindingKeys) {
            Binding binding = BindingBuilder.bind(main).to(events).with(Objects.requireNonNull(key, "binding key"));
            declarables.add(binding);
        }
        declarables.add(BindingBuilder.bind(dead).to(deadLetters).with(deadLetterQueue));
        return new Declarables(declarables);
    }

    public static TopicExchange eventsExchange() {
        return new TopicExchange(EVENTS_EXCHANGE, true, false);
    }

    public static TopicExchange deadLetterExchange() {
        return new TopicExchange(DEAD_LETTER_EXCHANGE, true, false);
    }

    private static void requireQueueName(String queue) {
        if (queue == null || queue.length() > 200 || !QUEUE_NAME.matcher(queue).matches()) {
            throw new IllegalArgumentException("Queue name must look like <service>.<purpose>: " + queue);
        }
    }
}
