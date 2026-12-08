package dev.khmercraft.test.container;

import java.util.UUID;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.containers.RabbitMQContainer;
import org.testcontainers.utility.DockerImageName;

/** Shared Postgres, RabbitMQ, and Redis containers started once for the test JVM. */
public final class TestInfrastructure {

    public static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:17-alpine")
            .withDatabaseName("khmercraft_test")
            .withUsername("khmercraft_test")
            .withPassword(UUID.randomUUID().toString());

    public static final RabbitMQContainer RABBIT = new RabbitMQContainer("rabbitmq:4-management-alpine");

    private static final String REDIS_PASSWORD = UUID.randomUUID().toString();

    public static final GenericContainer<?> REDIS = new GenericContainer<>(DockerImageName.parse("redis:7.4-alpine"))
            .withExposedPorts(6379)
            .withCommand("redis-server", "--requirepass", REDIS_PASSWORD);

    static {
        POSTGRES.start();
        RABBIT.start();
        REDIS.start();
    }

    private TestInfrastructure() {}

    public static String redisPassword() {
        return REDIS_PASSWORD;
    }
}
