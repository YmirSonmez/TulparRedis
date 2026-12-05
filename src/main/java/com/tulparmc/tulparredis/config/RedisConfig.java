package com.tulparmc.tulparredis.config;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

/**
 * Connection settings for {@link com.tulparmc.tulparredis.TulparRedis}.
 *
 * <p>
 * Plain POJO on purpose — TulparRedis has no dependency on any particular
 * config/serialization framework so it can be embedded in Paper plugins,
 * Velocity plugins, or plain JVM applications alike. Host projects are free
 * to populate this however they load configuration (YAML, TOML, env vars,
 * hardcoded).
 * </p>
 */
@Getter
@Setter
@Builder(toBuilder = true)
@AllArgsConstructor
@NoArgsConstructor
@ToString(exclude = "password")
public class RedisConfig {

    @Builder.Default
    private String host = "localhost";

    @Builder.Default
    private int port = 6379;

    /** Empty string means no authentication. */
    @Builder.Default
    private String password = "";

    /** Redis logical database index (0-15 by default). */
    @Builder.Default
    private int database = 0;

    @Builder.Default
    private boolean ssl = false;

    /** Connection/socket timeout in milliseconds. */
    @Builder.Default
    private int timeoutMillis = 2000;

    /**
     * Prefix applied to every key TulparRedis reads or writes. Useful to
     * namespace keys when multiple applications share the same Redis instance,
     * e.g. {@code "tulpar:"} turns key {@code "player:uuid"} into
     * {@code "tulpar:player:uuid"}.
     */
    @Builder.Default
    private String keyPrefix = "";

    /** Client name reported to Redis (visible via {@code CLIENT LIST}). */
    @Builder.Default
    private String clientName = "TulparRedis";

    @Builder.Default
    private PoolSettings pool = PoolSettings.builder().build();

    public boolean hasPassword() {
        return password != null && !password.isEmpty();
    }

    @Getter
    @Setter
    @Builder(toBuilder = true)
    @AllArgsConstructor
    @NoArgsConstructor
    public static class PoolSettings {

        /** Maximum number of connections in the pool. */
        @Builder.Default
        private int maxTotal = 16;

        /** Maximum number of idle connections kept in the pool. */
        @Builder.Default
        private int maxIdle = 8;

        /** Minimum number of idle connections kept in the pool. */
        @Builder.Default
        private int minIdle = 2;

        /** Maximum time (ms) to wait for a connection before failing. */
        @Builder.Default
        private long maxWaitMillis = 3000L;

        /** Validate a connection with PING before handing it out. */
        @Builder.Default
        private boolean testOnBorrow = true;

        /** Validate idle connections in the background. */
        @Builder.Default
        private boolean testWhileIdle = true;

        /** How often (ms) the idle-connection validation thread runs. */
        @Builder.Default
        private long timeBetweenEvictionRunsMillis = 30000L;

        /** Minimum idle time (ms) before a connection becomes eligible for eviction. */
        @Builder.Default
        private long minEvictableIdleTimeMillis = 60000L;
    }
}
