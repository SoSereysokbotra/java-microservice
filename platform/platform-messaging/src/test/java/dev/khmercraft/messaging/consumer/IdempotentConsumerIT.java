package dev.khmercraft.messaging.consumer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.awaitility.Awaitility.await;

import dev.khmercraft.messaging.EventEnvelope;
import dev.khmercraft.messaging.EventJson;
import dev.khmercraft.messaging.EventTopology;
import dev.khmercraft.messaging.MalformedEventException;
import dev.khmercraft.messaging.MessagingContainers;
import dev.khmercraft.messaging.config.PlatformMessagingAutoConfiguration;
import dev.khmercraft.messaging.outbox.Outbox;
import dev.khmercraft.messaging.outbox.OutboxMessage;
import dev.khmercraft.messaging.outbox.OutboxRelay;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.rabbit.core.RabbitAdmin;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.autoconfigure.amqp.RabbitAutoConfiguration;
import org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration;
import org.springframework.boot.autoconfigure.jdbc.DataSourceTransactionManagerAutoConfiguration;
import org.springframework.boot.autoconfigure.jdbc.JdbcTemplateAutoConfiguration;
import org.springframework.boot.autoconfigure.transaction.TransactionAutoConfiguration;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Consumer guarantees (EVENT_AND_SAGA_DESIGN §4, §10): duplicate delivery changes state once, unknown
 * types are skipped, a failed handler releases its claim, poison messages land in {@code dlq.<queue>}
 * after bounded retry, malformed messages land there immediately.
 */
class IdempotentConsumerIT {

    static final String QUEUE = "test.widget-events";
    static final String GROUP = "test.widget-events";

    private final JdbcTemplate jdbc = new JdbcTemplate(MessagingContainers.dataSource());
    private final PlatformTransactionManager transactionManager = new DataSourceTransactionManager(jdbc.getDataSource());

    @BeforeEach
    void cleanDatabase() {
        jdbc.execute("CREATE TABLE IF NOT EXISTS test_effects (consumer_group TEXT NOT NULL, event_id UUID NOT NULL)");
        MessagingContainers.truncate(jdbc);
        jdbc.execute("TRUNCATE test_effects");
    }

    private static Message message(UUID id, String type) {
        EventEnvelope envelope = new EventEnvelope(id, type, "widget-service", "widget/" + UUID.randomUUID(),
                Instant.now(), null, null, 1, EventJson.toData(Map.of("widgetId", UUID.randomUUID())));
        MessageProperties properties = new MessageProperties();
        properties.setMessageId(id.toString());
        properties.setType(type);
        return new Message(EventJson.writeBytes(envelope), properties);
    }

    private int effects() {
        return jdbc.queryForObject("SELECT count(*) FROM test_effects", Integer.class);
    }

    private int claims() {
        return jdbc.queryForObject("SELECT count(*) FROM processed_events", Integer.class);
    }

    // --- base class, direct invocation --------------------------------------------------

    @Test
    void duplicateDeliveryChangesStateOnce() {
        WidgetConsumer consumer = new WidgetConsumer(GROUP, new ProcessedEvents(jdbc), transactionManager, jdbc);
        Message message = message(UUID.randomUUID(), "widget.created.v1");

        consumer.consume(message);
        consumer.consume(message);

        assertThat(effects()).isEqualTo(1);
        assertThat(claims()).isEqualTo(1);
    }

    @Test
    void eachConsumerGroupProcessesTheEventOnce() {
        Message message = message(UUID.randomUUID(), "widget.created.v1");
        new WidgetConsumer("test.search-index", new ProcessedEvents(jdbc), transactionManager, jdbc).consume(message);
        new WidgetConsumer("test.notifications", new ProcessedEvents(jdbc), transactionManager, jdbc).consume(message);
        new WidgetConsumer("test.notifications", new ProcessedEvents(jdbc), transactionManager, jdbc).consume(message);

        assertThat(effects()).isEqualTo(2);
    }

    @Test
    void unknownTypeIsSkippedWithoutAClaim() {
        new WidgetConsumer(GROUP, new ProcessedEvents(jdbc), transactionManager, jdbc)
                .consume(message(UUID.randomUUID(), "gadget.created.v1"));

        assertThat(effects()).isZero();
        assertThat(claims()).isZero();
    }

    @Test
    void failedHandlerReleasesItsClaimSoTheRetryProcessesIt() {
        WidgetConsumer consumer = new WidgetConsumer(GROUP, new ProcessedEvents(jdbc), transactionManager, jdbc);
        consumer.failuresRemaining.set(1);
        Message message = message(UUID.randomUUID(), "widget.created.v1");

        assertThatThrownBy(() -> consumer.consume(message)).isInstanceOf(IllegalStateException.class);
        assertThat(claims()).isZero();
        assertThat(effects()).isZero();

        consumer.consume(message);
        assertThat(claims()).isEqualTo(1);
        assertThat(effects()).isEqualTo(1);
    }

    @Test
    void malformedMessageIsReportedAsMalformed() {
        WidgetConsumer consumer = new WidgetConsumer(GROUP, new ProcessedEvents(jdbc), transactionManager, jdbc);

        assertThatThrownBy(() -> consumer.consume(new Message("{\"not\":\"an envelope\"}".getBytes(StandardCharsets.UTF_8))))
                .isInstanceOf(MalformedEventException.class);
        assertThat(claims()).isZero();
    }

    @Test
    void claimOutsideATransactionIsRefused() {
        assertThatThrownBy(() -> new ProcessedEvents(jdbc).claim(GROUP, UUID.randomUUID()))
                .isInstanceOf(IllegalStateException.class);
    }

    // --- full stack: auto-configuration + broker ---------------------------------------

    private static ApplicationContextRunner serviceContext() {
        return new ApplicationContextRunner()
                .withConfiguration(AutoConfigurations.of(
                        DataSourceAutoConfiguration.class,
                        DataSourceTransactionManagerAutoConfiguration.class,
                        TransactionAutoConfiguration.class,
                        JdbcTemplateAutoConfiguration.class,
                        RabbitAutoConfiguration.class,
                        PlatformMessagingAutoConfiguration.class))
                .withPropertyValues(
                        "spring.datasource.url=" + MessagingContainers.POSTGRES.getJdbcUrl(),
                        "spring.datasource.username=" + MessagingContainers.POSTGRES.getUsername(),
                        "spring.datasource.password=" + MessagingContainers.POSTGRES.getPassword(),
                        "spring.rabbitmq.host=" + MessagingContainers.RABBIT.getHost(),
                        "spring.rabbitmq.port=" + MessagingContainers.RABBIT.getAmqpPort(),
                        "spring.rabbitmq.username=" + MessagingContainers.RABBIT.getAdminUsername(),
                        "spring.rabbitmq.password=" + MessagingContainers.RABBIT.getAdminPassword());
    }

    private static String[] requiredSettings() {
        return new String[] {"spring.application.name=widget-service", "spring.rabbitmq.publisher-confirm-type=correlated"};
    }

    @Test
    void outboxToListenerEndToEndAppliesEachEventOnce() {
        serviceContext().withPropertyValues(requiredSettings()).withUserConfiguration(ListenerConfiguration.class).run(context -> {
            assertThat(context).hasNotFailed();
            Outbox outbox = context.getBean(Outbox.class);
            TransactionTemplate tx = new TransactionTemplate(context.getBean(PlatformTransactionManager.class));
            UUID widgetId = UUID.randomUUID();
            UUID eventId = tx.execute(status -> outbox.append(
                    OutboxMessage.of("widget", widgetId, "widget.created.v1", Map.of("widgetId", widgetId))));

            WidgetListener listener = context.getBean(WidgetListener.class);
            assertThat(context.getBean(OutboxRelay.class).relayOnce().published()).isEqualTo(1);
            await().atMost(Duration.ofSeconds(10)).until(() -> effects() == 1);

            // A broker redelivery of the same event is absorbed by the processed_events claim.
            Message duplicate = message(eventId, "widget.created.v1");
            context.getBean(RabbitTemplate.class).send(EventTopology.EVENTS_EXCHANGE, "widget.created.v1", duplicate);
            await().atMost(Duration.ofSeconds(10)).until(() -> listener.attempts.get() == 2);
            assertThat(effects()).isEqualTo(1);
            assertThat(claims()).isEqualTo(1);
        });
    }

    @Test
    void poisonEventIsRetriedFiveTimesThenDeadLetteredWithItsReason() {
        serviceContext().withPropertyValues(requiredSettings()).withUserConfiguration(ListenerConfiguration.class).run(context -> {
            WidgetListener listener = context.getBean(WidgetListener.class);
            listener.failuresRemaining.set(Integer.MAX_VALUE);
            RabbitTemplate template = context.getBean(RabbitTemplate.class);
            new RabbitAdmin(template.getConnectionFactory()).purgeQueue("dlq." + QUEUE, false);
            UUID eventId = UUID.randomUUID();

            template.send(EventTopology.EVENTS_EXCHANGE, "widget.created.v1", message(eventId, "widget.created.v1"));

            Message dead = template.receive("dlq." + QUEUE, 20_000);
            assertThat(dead).isNotNull();
            assertThat(dead.getMessageProperties().getMessageId()).isEqualTo(eventId.toString());
            assertThat((String) dead.getMessageProperties().getHeader(DeadLetterRecoverer.HEADER_EXCEPTION_TYPE))
                    .isEqualTo(IllegalStateException.class.getName());
            assertThat((String) dead.getMessageProperties().getHeader(DeadLetterRecoverer.HEADER_ORIGINAL_QUEUE))
                    .isEqualTo(QUEUE);
            assertThat(listener.attempts.get()).isEqualTo(ConsumerRetry.MAX_ATTEMPTS);
            assertThat(effects()).isZero();
            assertThat(claims()).isZero();
        });
    }

    @Test
    void malformedMessageIsDeadLetteredWithoutRetry() {
        serviceContext().withPropertyValues(requiredSettings()).withUserConfiguration(ListenerConfiguration.class).run(context -> {
            WidgetListener listener = context.getBean(WidgetListener.class);
            RabbitTemplate template = context.getBean(RabbitTemplate.class);
            new RabbitAdmin(template.getConnectionFactory()).purgeQueue("dlq." + QUEUE, false);

            template.send(EventTopology.EVENTS_EXCHANGE, "widget.created.v1",
                    new Message("not json".getBytes(StandardCharsets.UTF_8), new MessageProperties()));

            Message dead = template.receive("dlq." + QUEUE, 10_000);
            assertThat(dead).isNotNull();
            assertThat((String) dead.getMessageProperties().getHeader(DeadLetterRecoverer.HEADER_EXCEPTION_TYPE))
                    .isEqualTo(MalformedEventException.class.getName());
            assertThat(listener.attempts.get()).as("one delivery, no retries").isEqualTo(1);
        });
    }

    @Test
    void startupFailsWithoutApplicationNameOrCorrelatedConfirms() {
        serviceContext().withPropertyValues("spring.rabbitmq.publisher-confirm-type=correlated").run(context -> {
            assertThat(context).hasFailed();
            assertThat(context.getStartupFailure()).rootCause().hasMessageContaining("spring.application.name");
        });
        serviceContext().withPropertyValues("spring.application.name=widget-service").run(context -> {
            assertThat(context).hasFailed();
            assertThat(context.getStartupFailure()).rootCause().hasMessageContaining("publisher-confirm-type=correlated");
        });
    }

    // --- fixtures -----------------------------------------------------------------------

    static class WidgetConsumer extends IdempotentEventConsumer {

        final AtomicInteger failuresRemaining = new AtomicInteger();
        final AtomicInteger attempts = new AtomicInteger();
        private final JdbcTemplate jdbc;

        WidgetConsumer(String group, ProcessedEvents processedEvents, PlatformTransactionManager tm, JdbcTemplate jdbc) {
            super(group, processedEvents, tm);
            this.jdbc = jdbc;
        }

        @Override
        protected boolean supports(String type) {
            return type.startsWith("widget.");
        }

        @Override
        protected void handle(EventEnvelope event) {
            jdbc.update("INSERT INTO test_effects (consumer_group, event_id) VALUES (?, ?)", consumerGroup(), event.id());
            if (failuresRemaining.getAndUpdate(n -> Math.max(0, n - 1)) > 0) {
                throw new IllegalStateException("simulated handler failure");
            }
        }
    }

    static class WidgetListener extends WidgetConsumer {

        WidgetListener(ProcessedEvents processedEvents, PlatformTransactionManager tm, JdbcTemplate jdbc) {
            super(GROUP, processedEvents, tm, jdbc);
        }

        @RabbitListener(queues = QUEUE)
        public void onMessage(Message message) {
            attempts.incrementAndGet();
            consume(message);
        }
    }

    @Configuration(proxyBeanMethods = false)
    static class ListenerConfiguration {

        @Bean
        Declarables widgetQueue() {
            return EventTopology.consumerQueue(QUEUE, "widget.#");
        }

        @Bean
        WidgetListener widgetListener(ProcessedEvents processedEvents, PlatformTransactionManager tm, JdbcTemplate jdbc) {
            return new WidgetListener(processedEvents, tm, jdbc);
        }
    }
}
