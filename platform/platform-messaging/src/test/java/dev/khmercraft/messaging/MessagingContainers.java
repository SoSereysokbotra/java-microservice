package dev.khmercraft.messaging;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.connection.CachingConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.containers.RabbitMQContainer;

/**
 * Postgres 17 and RabbitMQ 4 started once per JVM (H2 is banned). The platform V1 migration is
 * applied with real Flyway, which also proves the shipped SQL is valid.
 */
public final class MessagingContainers {

    public static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:17-alpine");
    public static final RabbitMQContainer RABBIT = new RabbitMQContainer("rabbitmq:4-management-alpine");

    static {
        POSTGRES.start();
        RABBIT.start();
        Flyway.configure()
                .dataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword())
                .locations("classpath:db/platform")
                .load()
                .migrate();
    }

    private MessagingContainers() {
    }

    public static DataSource dataSource() {
        return new DriverManagerDataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
    }

    public static CachingConnectionFactory connectionFactory(boolean correlatedConfirms) {
        CachingConnectionFactory factory = new CachingConnectionFactory(RABBIT.getHost(), RABBIT.getAmqpPort());
        factory.setUsername(RABBIT.getAdminUsername());
        factory.setPassword(RABBIT.getAdminPassword());
        if (correlatedConfirms) {
            factory.setPublisherConfirmType(CachingConnectionFactory.ConfirmType.CORRELATED);
        }
        return factory;
    }

    /** Clears the shared tables between tests. */
    public static void truncate(JdbcTemplate jdbc) {
        jdbc.execute("TRUNCATE outbox_events, processed_events, idempotency_keys");
    }

    /** Receives until the queue stays empty for {@code quiet}. */
    public static List<Message> drain(RabbitTemplate template, String queue, Duration quiet) {
        List<Message> messages = new ArrayList<>();
        Message message;
        while ((message = template.receive(queue, quiet.toMillis())) != null) {
            messages.add(message);
        }
        return messages;
    }
}
