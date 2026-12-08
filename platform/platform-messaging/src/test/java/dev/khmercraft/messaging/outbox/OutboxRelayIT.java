package dev.khmercraft.messaging.outbox;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.khmercraft.common.domain.IdGenerator;
import dev.khmercraft.messaging.EventEnvelope;
import dev.khmercraft.messaging.EventJson;
import dev.khmercraft.messaging.EventTopology;
import dev.khmercraft.messaging.MessagingContainers;
import dev.khmercraft.messaging.consumer.IdempotentEventConsumer;
import dev.khmercraft.messaging.consumer.ProcessedEvents;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.Collectors;
import javax.sql.DataSource;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.rabbit.connection.CachingConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitAdmin;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * PHASE-P0 §5 {@code OutboxRelayIT}: a state change and its event row commit atomically; the relay
 * publishes exactly once; killing the relay mid-batch loses nothing and causes no duplicate effect.
 */
class OutboxRelayIT {

    private static final String TAP_QUEUE = "test.outbox-tap";
    private static final String TRACEPARENT = "00-4bf92f3577b34da6a3ce929d0e0e4736-00f067aa0ba902b7-01";
    private static final Duration QUIET = Duration.ofMillis(400);

    private static CachingConnectionFactory connectionFactory;
    private static RabbitTemplate rabbitTemplate;
    private static DataSource dataSource;

    private JdbcTemplate jdbc;
    private TransactionTemplate tx;
    private Outbox outbox;
    private RabbitOutboxPublisher publisher;

    record OrderPlaced(UUID orderId, BigDecimal total) {
    }

    @BeforeAll
    static void startInfrastructure() {
        dataSource = MessagingContainers.dataSource();
        connectionFactory = MessagingContainers.connectionFactory(true);
        rabbitTemplate = new RabbitTemplate(connectionFactory);
        RabbitAdmin admin = new RabbitAdmin(connectionFactory);
        admin.declareExchange(EventTopology.eventsExchange());
        // RabbitMQ 4 rejects transient non-exclusive queues.
        Queue tap = new Queue(TAP_QUEUE, true, false, false);
        admin.declareQueue(tap);
        admin.declareBinding(BindingBuilder.bind(tap).to(EventTopology.eventsExchange()).with("#"));
        new JdbcTemplate(dataSource).execute(
                "CREATE TABLE IF NOT EXISTS test_widgets (id UUID PRIMARY KEY, name TEXT NOT NULL)");
        new JdbcTemplate(dataSource).execute(
                "CREATE TABLE IF NOT EXISTS test_effects (consumer_group TEXT NOT NULL, event_id UUID NOT NULL)");
    }

    @AfterAll
    static void stopInfrastructure() {
        connectionFactory.destroy();
    }

    @BeforeEach
    void setUp() {
        jdbc = new JdbcTemplate(dataSource);
        tx = new TransactionTemplate(new DataSourceTransactionManager(dataSource));
        MessagingContainers.truncate(jdbc);
        jdbc.execute("TRUNCATE test_widgets, test_effects");
        new RabbitAdmin(connectionFactory).purgeQueue(TAP_QUEUE, false);
        outbox = new Outbox(jdbc, new IdGenerator(), Clock.systemUTC(), () -> Optional.of(TRACEPARENT), "order-service");
        publisher = new RabbitOutboxPublisher(rabbitTemplate);
    }

    private OutboxRelay relay(OutboxPublisher outboxPublisher) {
        return new OutboxRelay(jdbc, tx, outboxPublisher, Clock.systemUTC());
    }

    private List<UUID> appendOrders(int count) {
        List<UUID> ids = new ArrayList<>();
        tx.executeWithoutResult(status -> {
            for (int i = 0; i < count; i++) {
                UUID orderId = UUID.randomUUID();
                ids.add(outbox.append(new OutboxMessage("order", orderId, "order.placed.v1",
                        new OrderPlaced(orderId, new BigDecimal("84.50")), "order:" + orderId + ":placed")));
            }
        });
        return ids;
    }

    private List<Message> tap() {
        return MessagingContainers.drain(rabbitTemplate, TAP_QUEUE, QUIET);
    }

    private static UUID eventId(Message message) {
        return UUID.fromString(message.getMessageProperties().getMessageId());
    }

    // --- schema -------------------------------------------------------------------------

    @Test
    void platformMigrationCreatesTheSpec2112Columns() {
        List<String> columns = jdbc.queryForList("""
                SELECT column_name FROM information_schema.columns
                 WHERE table_name = 'outbox_events' ORDER BY ordinal_position""", String.class);

        assertThat(columns).containsExactly("id", "aggregate_type", "aggregate_id", "event_type", "event_version",
                "payload", "headers", "occurred_at", "published_at", "attempts", "last_error");
        assertThat(jdbc.queryForList("""
                SELECT a.attname FROM pg_index i JOIN pg_attribute a
                  ON a.attrelid = i.indrelid AND a.attnum = ANY(i.indkey)
                 WHERE i.indrelid = 'processed_events'::regclass AND i.indisprimary""", String.class))
                .containsExactlyInAnyOrder("consumer_group", "event_id");
    }

    // --- atomicity (A-14) ---------------------------------------------------------------

    @Test
    void stateChangeAndEventCommitTogether() {
        UUID widgetId = UUID.randomUUID();
        tx.executeWithoutResult(status -> {
            jdbc.update("INSERT INTO test_widgets (id, name) VALUES (?, ?)", widgetId, "lamp");
            outbox.append(OutboxMessage.of("widget", widgetId, "widget.created.v1", Map.of("widgetId", widgetId)));
        });

        assertThat(jdbc.queryForObject("SELECT count(*) FROM test_widgets", Integer.class)).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM outbox_events WHERE aggregate_id = ?", Integer.class, widgetId))
                .isEqualTo(1);
    }

    @Test
    void stateChangeAndEventRollBackTogether() {
        UUID widgetId = UUID.randomUUID();
        assertThatThrownBy(() -> tx.executeWithoutResult(status -> {
            jdbc.update("INSERT INTO test_widgets (id, name) VALUES (?, ?)", widgetId, "lamp");
            outbox.append(OutboxMessage.of("widget", widgetId, "widget.created.v1", Map.of("widgetId", widgetId)));
            throw new IllegalStateException("business rule failed after the append");
        })).isInstanceOf(IllegalStateException.class);

        assertThat(jdbc.queryForObject("SELECT count(*) FROM test_widgets", Integer.class)).isZero();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM outbox_events", Integer.class)).isZero();
    }

    @Test
    void appendOutsideATransactionIsRefused() {
        assertThatThrownBy(() -> outbox.append(OutboxMessage.of("widget", UUID.randomUUID(), "widget.created.v1", Map.of())))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("A-14");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM outbox_events", Integer.class)).isZero();
    }

    // --- relay --------------------------------------------------------------------------

    @Test
    void relayPublishesEachEventExactlyOnceAsAnAppendixAEnvelope() {
        List<UUID> ids = appendOrders(3);

        OutboxRelay relay = relay(publisher);
        assertThat(relay.relayOnce()).isEqualTo(new OutboxRelay.BatchResult(3, 0));
        assertThat(relay.relayOnce()).isEqualTo(new OutboxRelay.BatchResult(0, 0));

        List<Message> messages = tap();
        assertThat(messages).extracting(OutboxRelayIT::eventId).containsExactlyElementsOf(ids);
        Message first = messages.get(0);
        assertThat(first.getMessageProperties().getReceivedRoutingKey()).isEqualTo("order.placed.v1");
        assertThat(first.getMessageProperties().getReceivedExchange()).isEqualTo("kc.events");
        assertThat(first.getMessageProperties().getReceivedDeliveryMode()).isEqualTo(MessageDeliveryMode.PERSISTENT);
        assertThat(first.getMessageProperties().getType()).isEqualTo("order.placed.v1");
        assertThat((String) first.getMessageProperties().getHeader("traceparent")).isEqualTo(TRACEPARENT);

        EventEnvelope envelope = EventJson.readEnvelope(first.getBody());
        assertThat(envelope.id()).isEqualTo(ids.get(0));
        assertThat(envelope.source()).isEqualTo("order-service");
        assertThat(envelope.subject()).startsWith("order/");
        assertThat(envelope.version()).isEqualTo(1);
        assertThat(envelope.traceparent()).isEqualTo(TRACEPARENT);
        assertThat(envelope.idempotencyKey()).endsWith(":placed");
        assertThat(envelope.data().get("total").asText()).isEqualTo("84.50");

        assertThat(jdbc.queryForObject(
                "SELECT count(*) FROM outbox_events WHERE published_at IS NOT NULL AND attempts = 0", Integer.class))
                .isEqualTo(3);
        assertThat(relay.pendingCount()).isZero();
    }

    @Test
    void killingTheRelayMidBatchLosesNothingAndDuplicatesNoEffect() {
        Set<UUID> appended = new HashSet<>(appendOrders(10));

        // Publishes six envelopes to the real broker, then the process "dies" before the batch commits.
        OutboxPublisher crashing = envelopes -> {
            publisher.publish(envelopes.subList(0, 6));
            throw new IllegalStateException("simulated relay crash");
        };
        assertThatThrownBy(() -> relay(crashing).relayOnce()).isInstanceOf(IllegalStateException.class);
        assertThat(relay(publisher).pendingCount()).as("nothing marked published by the dead relay").isEqualTo(10);

        assertThat(relay(publisher).relayOnce()).isEqualTo(new OutboxRelay.BatchResult(10, 0));

        List<Message> delivered = tap();
        Set<UUID> deliveredIds = delivered.stream().map(OutboxRelayIT::eventId).collect(Collectors.toSet());
        assertThat(deliveredIds).as("no gaps").isEqualTo(appended);
        assertThat(delivered).as("at-least-once: the six pre-crash sends are redelivered").hasSize(16);

        RecordingConsumer consumer = new RecordingConsumer("test.recorder", new ProcessedEvents(jdbc), jdbc);
        delivered.forEach(consumer::consume);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM test_effects", Integer.class))
                .as("idempotent consumer: one effect per event").isEqualTo(10);
    }

    @Test
    void unconfirmedEventIsKeptWithItsErrorAndRetried() {
        List<UUID> ids = appendOrders(3);
        UUID rejected = ids.get(1);
        OutboxPublisher nackOne = envelopes -> {
            List<OutboxPublisher.Result> results = new ArrayList<>();
            for (EventEnvelope envelope : envelopes) {
                results.add(envelope.id().equals(rejected)
                        ? OutboxPublisher.Result.failed(envelope.id(), "broker nack: test")
                        : publisher.publish(List.of(envelope)).get(0));
            }
            return results;
        };

        assertThat(relay(nackOne).relayOnce()).isEqualTo(new OutboxRelay.BatchResult(2, 1));
        Map<String, Object> row = jdbc.queryForMap(
                "SELECT published_at, attempts, last_error FROM outbox_events WHERE id = ?", rejected);
        assertThat(row.get("published_at")).isNull();
        assertThat(row.get("attempts")).isEqualTo(1);
        assertThat(row.get("last_error")).isEqualTo("broker nack: test");

        assertThat(relay(publisher).relayOnce()).isEqualTo(new OutboxRelay.BatchResult(1, 0));
        assertThat(jdbc.queryForObject("SELECT last_error FROM outbox_events WHERE id = ?", String.class, rejected)).isNull();
        assertThat(tap()).extracting(OutboxRelayIT::eventId).containsExactlyInAnyOrderElementsOf(ids);
    }

    @Test
    void concurrentRelaysNeverPublishTheSameRow() throws Exception {
        Set<UUID> appended = new HashSet<>(appendOrders(250));
        ExecutorService pool = Executors.newFixedThreadPool(3);
        try {
            Callable<Integer> drainer = () -> {
                OutboxRelay relay = relay(publisher);
                int published = 0;
                OutboxRelay.BatchResult result;
                while ((result = relay.relayOnce()).published() > 0) {
                    published += result.published();
                }
                return published;
            };
            List<Future<Integer>> futures = pool.invokeAll(Collections.nCopies(3, drainer));
            int total = 0;
            for (Future<Integer> future : futures) {
                total += future.get();
            }
            assertThat(total).isEqualTo(250);
        } finally {
            pool.shutdownNow();
        }

        List<Message> delivered = tap();
        assertThat(delivered).hasSize(250);
        assertThat(delivered.stream().map(OutboxRelayIT::eventId).collect(Collectors.toSet())).isEqualTo(appended);
    }

    @Test
    void publisherRefusesAConnectionWithoutCorrelatedConfirms() {
        CachingConnectionFactory plain = MessagingContainers.connectionFactory(false);
        try {
            assertThatThrownBy(() -> new RabbitOutboxPublisher(new RabbitTemplate(plain)))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("publisher-confirm-type=correlated");
        } finally {
            plain.destroy();
        }
    }

    // --- retention ----------------------------------------------------------------------

    @Test
    void retentionPurgesOnlyExpiredPublishedRowsAndOldClaims() {
        List<UUID> ids = appendOrders(3);
        Instant now = Instant.parse("2026-12-07T00:00:00Z");
        OffsetDateTime eightDaysAgo = OffsetDateTime.ofInstant(now.minus(Duration.ofDays(8)), ZoneOffset.UTC);
        OffsetDateTime yesterday = OffsetDateTime.ofInstant(now.minus(Duration.ofDays(1)), ZoneOffset.UTC);
        jdbc.update("UPDATE outbox_events SET published_at = ? WHERE id = ?", eightDaysAgo, ids.get(0));
        jdbc.update("UPDATE outbox_events SET published_at = ? WHERE id = ?", yesterday, ids.get(1));
        jdbc.update("UPDATE outbox_events SET occurred_at = ? WHERE id = ?", eightDaysAgo, ids.get(2));
        jdbc.update("INSERT INTO processed_events (consumer_group, event_id, processed_at) VALUES ('g.a', ?, ?)",
                UUID.randomUUID(), OffsetDateTime.ofInstant(now.minus(Duration.ofDays(31)), ZoneOffset.UTC));
        jdbc.update("INSERT INTO processed_events (consumer_group, event_id, processed_at) VALUES ('g.a', ?, ?)",
                UUID.randomUUID(), yesterday);

        int purged = new MessagingRetention(jdbc, Clock.fixed(now, ZoneOffset.UTC)).purge();

        assertThat(purged).isEqualTo(2);
        assertThat(jdbc.queryForList("SELECT id FROM outbox_events", UUID.class))
                .containsExactlyInAnyOrder(ids.get(1), ids.get(2));
        assertThat(jdbc.queryForObject("SELECT count(*) FROM processed_events", Integer.class)).isEqualTo(1);
    }

    /** Records one row per handled event, so duplicate effects would be visible. */
    static final class RecordingConsumer extends IdempotentEventConsumer {

        private final JdbcTemplate jdbc;

        RecordingConsumer(String group, ProcessedEvents processedEvents, JdbcTemplate jdbc) {
            super(group, processedEvents, new DataSourceTransactionManager(jdbc.getDataSource()));
            this.jdbc = jdbc;
        }

        @Override
        protected boolean supports(String type) {
            return type.startsWith("order.");
        }

        @Override
        protected void handle(EventEnvelope event) {
            jdbc.update("INSERT INTO test_effects (consumer_group, event_id) VALUES (?, ?)", consumerGroup(), event.id());
        }
    }
}
