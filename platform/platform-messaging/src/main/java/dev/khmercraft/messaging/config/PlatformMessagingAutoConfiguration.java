package dev.khmercraft.messaging.config;

import dev.khmercraft.common.domain.IdGenerator;
import dev.khmercraft.messaging.EventTopology;
import dev.khmercraft.messaging.Traceparent;
import dev.khmercraft.messaging.consumer.ConsumerRetry;
import dev.khmercraft.messaging.consumer.DeadLetterRecoverer;
import dev.khmercraft.messaging.consumer.ProcessedEvents;
import dev.khmercraft.messaging.outbox.MessagingRetention;
import dev.khmercraft.messaging.outbox.Outbox;
import dev.khmercraft.messaging.outbox.OutboxBacklogMetrics;
import dev.khmercraft.messaging.outbox.OutboxPublisher;
import dev.khmercraft.messaging.outbox.OutboxRelay;
import dev.khmercraft.messaging.outbox.OutboxRelayScheduler;
import dev.khmercraft.messaging.outbox.RabbitOutboxPublisher;
import io.micrometer.tracing.Tracer;
import java.time.Clock;
import org.springframework.amqp.core.AcknowledgeMode;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.config.SimpleRabbitListenerContainerFactory;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.amqp.RabbitAutoConfiguration;
import org.springframework.boot.autoconfigure.amqp.SimpleRabbitListenerContainerFactoryConfigurer;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Wires the outbox, relay, idempotent-consumer support and the platform listener container factory
 * for every service that has both RabbitMQ and JDBC (spec §11.5, P0-T6).
 *
 * <p>Required configuration (startup fails without it): {@code spring.application.name} (envelope
 * {@code source}) and {@code spring.rabbitmq.publisher-confirm-type=correlated}. Services add
 * {@code classpath:db/platform} to {@code spring.flyway.locations} for the shared tables.
 */
@AutoConfiguration(before = RabbitAutoConfiguration.class)
@ConditionalOnClass({RabbitTemplate.class, JdbcTemplate.class})
public class PlatformMessagingAutoConfiguration {

    @Bean
    public TopicExchange kcEventsExchange() {
        return EventTopology.eventsExchange();
    }

    @Bean
    public TopicExchange kcDeadLetterExchange() {
        return EventTopology.deadLetterExchange();
    }

    @Bean
    @ConditionalOnMissingBean
    public Traceparent.Provider traceparentProvider() {
        return Traceparent.Provider.none();
    }

    @Bean
    public Outbox outbox(
            JdbcTemplate jdbcTemplate,
            ObjectProvider<Clock> clock,
            ObjectProvider<IdGenerator> idGenerator,
            Traceparent.Provider traceparentProvider,
            Environment environment) {
        Clock effectiveClock = clock.getIfAvailable(Clock::systemUTC);
        return new Outbox(
                jdbcTemplate,
                idGenerator.getIfAvailable(() -> new IdGenerator(effectiveClock)),
                effectiveClock,
                traceparentProvider,
                environment.getProperty("spring.application.name"));
    }

    @Bean
    public ProcessedEvents processedEvents(JdbcTemplate jdbcTemplate) {
        return new ProcessedEvents(jdbcTemplate);
    }

    @Bean
    @ConditionalOnMissingBean
    public OutboxPublisher outboxPublisher(RabbitTemplate rabbitTemplate) {
        return new RabbitOutboxPublisher(rabbitTemplate);
    }

    @Bean
    public OutboxRelay outboxRelay(
            JdbcTemplate jdbcTemplate,
            PlatformTransactionManager transactionManager,
            OutboxPublisher outboxPublisher,
            ObjectProvider<Clock> clock) {
        return new OutboxRelay(
                jdbcTemplate, new TransactionTemplate(transactionManager), outboxPublisher, clock.getIfAvailable(Clock::systemUTC));
    }

    @Bean
    public OutboxBacklogMetrics outboxBacklogMetrics(OutboxRelay outboxRelay, Environment environment) {
        return new OutboxBacklogMetrics(outboxRelay::pendingCount, environment.getProperty("spring.application.name"));
    }

    @Bean
    public MessagingRetention messagingRetention(JdbcTemplate jdbcTemplate, ObjectProvider<Clock> clock) {
        return new MessagingRetention(jdbcTemplate, clock.getIfAvailable(Clock::systemUTC));
    }

    @Bean
    public OutboxRelayScheduler outboxRelayScheduler(OutboxRelay outboxRelay, MessagingRetention messagingRetention) {
        return new OutboxRelayScheduler(outboxRelay, messagingRetention);
    }

    @Bean
    public DeadLetterRecoverer deadLetterRecoverer(RabbitTemplate rabbitTemplate, ObjectProvider<Clock> clock) {
        return new DeadLetterRecoverer(rabbitTemplate, clock.getIfAvailable(Clock::systemUTC));
    }

    /**
     * Replaces Boot's default factory (same bean name): acknowledgement only after the listener, and
     * therefore its local transaction, completes; no requeue on rejection; bounded retry, then DLQ.
     */
    @Bean(name = "rabbitListenerContainerFactory")
    public SimpleRabbitListenerContainerFactory rabbitListenerContainerFactory(
            SimpleRabbitListenerContainerFactoryConfigurer configurer,
            ConnectionFactory connectionFactory,
            DeadLetterRecoverer deadLetterRecoverer) {
        SimpleRabbitListenerContainerFactory factory = new SimpleRabbitListenerContainerFactory();
        configurer.configure(factory, connectionFactory);
        factory.setAcknowledgeMode(AcknowledgeMode.AUTO);
        factory.setDefaultRequeueRejected(false);
        factory.setAdviceChain(ConsumerRetry.interceptor(deadLetterRecoverer));
        return factory;
    }

    @Configuration(proxyBeanMethods = false)
    @ConditionalOnClass(Tracer.class)
    static class TracingConfiguration {

        @Bean
        @ConditionalOnMissingBean
        Traceparent.Provider micrometerTraceparentProvider(ObjectProvider<Tracer> tracer) {
            return new MicrometerTraceparentProvider(tracer);
        }
    }
}
