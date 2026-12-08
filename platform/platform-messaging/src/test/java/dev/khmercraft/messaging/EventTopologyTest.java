package dev.khmercraft.messaging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.core.Queue;

class EventTopologyTest {

    @Test
    void namesFollowAdr0001() {
        assertThat(EventTopology.EVENTS_EXCHANGE).isEqualTo("kc.events");
        assertThat(EventTopology.DEAD_LETTER_EXCHANGE).isEqualTo("kc.dlx");
        assertThat(EventTopology.deadLetterQueueName("notification.order-events")).isEqualTo("dlq.notification.order-events");
        assertThat(EventTopology.eventsExchange().isDurable()).isTrue();
    }

    @Test
    void consumerQueueDeadLettersIntoItsDlq() {
        Declarables declarables = EventTopology.consumerQueue("payout.order-events", "order.delivered.v1", "payment.refunded.v1");

        List<Queue> queues = declarables.getDeclarablesByType(Queue.class);
        Queue main = queues.stream().filter(q -> q.getName().equals("payout.order-events")).findFirst().orElseThrow();
        Queue dead = queues.stream().filter(q -> q.getName().equals("dlq.payout.order-events")).findFirst().orElseThrow();
        assertThat(main.isDurable()).isTrue();
        assertThat(main.getArguments())
                .containsEntry("x-dead-letter-exchange", "kc.dlx")
                .containsEntry("x-dead-letter-routing-key", "dlq.payout.order-events");
        assertThat(dead.isDurable()).isTrue();

        List<Binding> bindings = declarables.getDeclarablesByType(Binding.class);
        assertThat(bindings).extracting(Binding::getExchange, Binding::getRoutingKey, Binding::getDestination)
                .containsExactlyInAnyOrder(
                        org.assertj.core.groups.Tuple.tuple("kc.events", "order.delivered.v1", "payout.order-events"),
                        org.assertj.core.groups.Tuple.tuple("kc.events", "payment.refunded.v1", "payout.order-events"),
                        org.assertj.core.groups.Tuple.tuple("kc.dlx", "dlq.payout.order-events", "dlq.payout.order-events"));
    }

    @Test
    void rejectsUnscopedQueueNamesAndMissingBindings() {
        assertThatThrownBy(() -> EventTopology.consumerQueue("orders", "order.placed.v1"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> EventTopology.consumerQueue("payout.order-events"))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
