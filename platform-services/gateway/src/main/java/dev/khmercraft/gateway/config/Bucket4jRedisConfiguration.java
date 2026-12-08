package dev.khmercraft.gateway.config;

import io.github.bucket4j.distributed.proxy.AsyncProxyManager;
import io.github.bucket4j.redis.lettuce.Bucket4jLettuce;
import io.github.bucket4j.distributed.ExpirationAfterWriteStrategy;
import io.lettuce.core.RedisClient;
import io.lettuce.core.RedisURI;
import io.lettuce.core.codec.ByteArrayCodec;
import io.lettuce.core.api.StatefulRedisConnection;
import java.nio.charset.StandardCharsets;
import org.springframework.boot.autoconfigure.data.redis.RedisProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class Bucket4jRedisConfiguration {

    @Bean(destroyMethod = "shutdown")
    RedisClient bucket4jRedisClient(RedisProperties properties) {
        RedisURI.Builder builder = RedisURI.Builder.redis(properties.getHost(), properties.getPort());
        if (properties.getPassword() != null && !properties.getPassword().isEmpty()) {
            builder.withPassword(properties.getPassword().toCharArray());
        }
        builder.withDatabase(properties.getDatabase());
        return RedisClient.create(builder.build());
    }

    @Bean(destroyMethod = "close")
    StatefulRedisConnection<byte[], byte[]> bucket4jRedisConnection(RedisClient bucket4jRedisClient) {
        return bucket4jRedisClient.connect(ByteArrayCodec.INSTANCE);
    }

    @Bean
    AsyncProxyManager<String> bucket4jProxyManager(
            StatefulRedisConnection<byte[], byte[]> connection, GatewayProperties properties) {
        return Bucket4jLettuce.casBasedBuilder(connection)
                .expirationAfterWrite(ExpirationAfterWriteStrategy.basedOnTimeForRefillingBucketUpToMax(
                        properties.getGlobalRateWindow()))
                .build()
                .withMapper((String key) -> key.getBytes(StandardCharsets.UTF_8))
                .asAsync();
    }
}
