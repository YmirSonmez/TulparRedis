package com.tulparmc.tulparredis;

import com.tulparmc.tulparredis.config.RedisConfig;
import com.tulparmc.tulparredis.core.RedisConnectionManager;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executors;
import java.util.logging.Logger;

/**
 * Fluent builder for {@link TulparRedis}.
 *
 * <h3>Usage:</h3>
 *
 * <pre>{@code
 * TulparRedis redis = TulparRedis.builder()
 *         .host("localhost")
 *         .port(6379)
 *         .password("secret")
 *         .keyPrefix("survival:")
 *         .build();
 * }</pre>
 *
 * @see TulparRedis
 */
public class TulparRedisBuilder {

    private RedisConfig config = RedisConfig.builder().build();
    private Logger logger = Logger.getLogger("TulparRedis");

    /** Replaces the whole configuration at once, e.g. when the host application already parsed its own config file. */
    public TulparRedisBuilder config(RedisConfig config) {
        this.config = config;
        return this;
    }

    public TulparRedisBuilder logger(Logger logger) {
        this.logger = logger;
        return this;
    }

    public TulparRedisBuilder host(String host) {
        config.setHost(host);
        return this;
    }

    public TulparRedisBuilder port(int port) {
        config.setPort(port);
        return this;
    }

    public TulparRedisBuilder password(String password) {
        config.setPassword(password);
        return this;
    }

    public TulparRedisBuilder database(int database) {
        config.setDatabase(database);
        return this;
    }

    public TulparRedisBuilder ssl(boolean ssl) {
        config.setSsl(ssl);
        return this;
    }

    public TulparRedisBuilder timeoutMillis(int timeoutMillis) {
        config.setTimeoutMillis(timeoutMillis);
        return this;
    }

    public TulparRedisBuilder keyPrefix(String keyPrefix) {
        config.setKeyPrefix(keyPrefix);
        return this;
    }

    public TulparRedisBuilder clientName(String clientName) {
        config.setClientName(clientName);
        return this;
    }

    public TulparRedisBuilder pool(RedisConfig.PoolSettings pool) {
        config.setPool(pool);
        return this;
    }

    /**
     * Builds and connects the {@link TulparRedis} instance synchronously.
     *
     * @throws RuntimeException if the connection to Redis fails
     */
    public TulparRedis build() {
        RedisConnectionManager connectionManager = new RedisConnectionManager(config, logger);
        connectionManager.connect();
        return new TulparRedis(connectionManager, Executors.newCachedThreadPool(
                runnable -> {
                    Thread thread = new Thread(runnable, "TulparRedis-Async");
                    thread.setDaemon(true);
                    return thread;
                }), logger);
    }

    /** Builds asynchronously, off the calling thread. */
    public CompletableFuture<TulparRedis> buildAsync() {
        return CompletableFuture.supplyAsync(this::build);
    }
}
