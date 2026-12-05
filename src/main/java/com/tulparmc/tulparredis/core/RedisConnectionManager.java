package com.tulparmc.tulparredis.core;

import com.tulparmc.tulparredis.config.RedisConfig;
import redis.clients.jedis.ConnectionPoolConfig;
import redis.clients.jedis.DefaultJedisClientConfig;
import redis.clients.jedis.HostAndPort;
import redis.clients.jedis.Jedis;
import redis.clients.jedis.JedisClientConfig;
import redis.clients.jedis.RedisClient;
import redis.clients.jedis.SslOptions;
import redis.clients.jedis.UnifiedJedis;

import java.time.Duration;
import java.util.logging.Logger;

/**
 * Owns the client (with its own connection pool) to Redis and applies the shared key prefix.
 *
 * <p>
 * Kept free of any Bukkit/Velocity API so it works the same everywhere
 * TulparRedis is embedded.
 * </p>
 */
public class RedisConnectionManager {

    private final RedisConfig config;
    private final Logger logger;

    private RedisClient client;
    private volatile boolean connected = false;

    public RedisConnectionManager(RedisConfig config, Logger logger) {
        this.config = config;
        this.logger = logger;
    }

    /**
     * Initialize the connection pool and verify connectivity with a PING.
     */
    public synchronized void connect() {
        if (connected) {
            return;
        }

        HostAndPort hostAndPort = new HostAndPort(config.getHost(), config.getPort());
        JedisClientConfig clientConfig = buildClientConfig();
        ConnectionPoolConfig poolConfig = buildPoolConfig();

        this.client = RedisClient.builder().hostAndPort(hostAndPort).clientConfig(clientConfig).poolConfig(poolConfig).build();

        try {
            client.ping();
        } catch (Exception e) {
            client.close();
            client = null;
            throw new RuntimeException("Failed to connect to Redis at "
                    + config.getHost() + ":" + config.getPort(), e);
        }

        connected = true;
        logger.info("[TulparRedis] Connected to " + config.getHost() + ":" + config.getPort()
                + " (db " + config.getDatabase() + ")");
    }

    private JedisClientConfig buildClientConfig() {
        DefaultJedisClientConfig.Builder builder = DefaultJedisClientConfig.builder()
                .database(config.getDatabase())
                .clientName(config.getClientName())
                .socketTimeoutMillis(config.getTimeoutMillis())
                .connectionTimeoutMillis(config.getTimeoutMillis());

        if (config.isSsl()) {
            builder.sslOptions(SslOptions.defaults());
        }
        if (config.hasPassword()) {
            builder.password(config.getPassword());
        }

        return builder.build();
    }

    private ConnectionPoolConfig buildPoolConfig() {
        RedisConfig.PoolSettings pool = config.getPool();
        if (pool == null) {
            pool = RedisConfig.PoolSettings.builder().build();
        }

        ConnectionPoolConfig poolConfig = new ConnectionPoolConfig();
        poolConfig.setMaxTotal(pool.getMaxTotal());
        poolConfig.setMaxIdle(pool.getMaxIdle());
        poolConfig.setMinIdle(pool.getMinIdle());
        poolConfig.setMaxWait(Duration.ofMillis(pool.getMaxWaitMillis()));
        poolConfig.setTestOnBorrow(pool.isTestOnBorrow());
        poolConfig.setTestWhileIdle(pool.isTestWhileIdle());
        poolConfig.setTimeBetweenEvictionRuns(Duration.ofMillis(pool.getTimeBetweenEvictionRunsMillis()));
        poolConfig.setMinEvictableIdleDuration(Duration.ofMillis(pool.getMinEvictableIdleTimeMillis()));
        return poolConfig;
    }

    /**
     * The shared client: every command borrows a pooled connection and gives it back by itself. Never close it
     * (no try-with-resources): that closes the pool for everyone; {@link #disconnect()} does it.
     */
    public UnifiedJedis client() {
        if (!connected || client == null) {
            throw new IllegalStateException("RedisConnectionManager is not connected. Call connect() first.");
        }
        return client;
    }

    /**
     * Create a standalone (non-pooled) connection. Use this for blocking
     * operations like pub/sub {@code SUBSCRIBE}, which must not tie up a pool
     * slot for the lifetime of the subscription.
     */
    public Jedis createDedicatedConnection() {
        HostAndPort hostAndPort = new HostAndPort(config.getHost(), config.getPort());
        return new Jedis(hostAndPort, buildClientConfig());
    }

    /**
     * Apply the configured key prefix to a raw key.
     */
    public String key(String rawKey) {
        String prefix = config.getKeyPrefix();
        if (prefix == null || prefix.isEmpty()) {
            return rawKey;
        }
        return prefix + rawKey;
    }

    public boolean isConnected() {
        return connected && client != null && !client.getPool().isClosed();
    }

    public int getActiveConnections() {
        return client != null ? client.getPool().getNumActive() : 0;
    }

    public int getIdleConnections() {
        return client != null ? client.getPool().getNumIdle() : 0;
    }

    public int getWaitersCount() {
        return client != null ? client.getPool().getNumWaiters() : 0;
    }

    public synchronized void disconnect() {
        connected = false;
        if (client != null) {
            client.close();
            logger.info("[TulparRedis] Connection pool closed");
        }
        client = null;
    }
}
