package com.tulparmc.tulparredis;

import com.tulparmc.tulparredis.cache.TulparCache;
import com.tulparmc.tulparredis.core.RedisConnectionManager;
import com.tulparmc.tulparredis.lock.RedisDistributedLock;
import com.tulparmc.tulparredis.operations.HashOperations;
import com.tulparmc.tulparredis.operations.KeyOperations;
import com.tulparmc.tulparredis.operations.ListOperations;
import com.tulparmc.tulparredis.operations.SetOperations;
import com.tulparmc.tulparredis.operations.SortedSetOperations;
import com.tulparmc.tulparredis.operations.StringOperations;
import com.tulparmc.tulparredis.pubsub.TulparPubSub;
import com.tulparmc.tulparredis.repository.RedisRepository;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.logging.Logger;

/**
 * Main entry point for TulparRedis — a small, comfortable-to-use Redis
 * framework shared across TulparMC projects.
 *
 * <p>
 * Has no Bukkit/Paper/Velocity dependency, so the same jar drops into a Paper
 * plugin, a Velocity plugin, or any plain JVM application unchanged.
 * </p>
 *
 * <h3>Usage:</h3>
 *
 * <pre>{@code
 * TulparRedis redis = TulparRedis.builder()
 *         .host("localhost")
 *         .password("secret")
 *         .keyPrefix("network:")
 *         .build();
 *
 * redis.strings().set("greeting", "hello");
 * redis.cache().put("player:" + uuid, profile, 300);
 * redis.pubSub().subscribe("chat.global", (channel, message) -> broadcast(message));
 * redis.pubSub().publish("chat.global", "hello everyone");
 *
 * redis.shutdown();
 * }</pre>
 *
 * @see TulparRedisBuilder
 */
public class TulparRedis {

    private final RedisConnectionManager connectionManager;
    private final ExecutorService executor;
    private final Logger logger;

    private final StringOperations strings;
    private final HashOperations hashes;
    private final ListOperations lists;
    private final SetOperations sets;
    private final SortedSetOperations sortedSets;
    private final KeyOperations keys;
    private final TulparPubSub pubSub;

    private final ConcurrentHashMap<String, TulparCache> caches = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<Class<?>, RedisRepository<?, ?>> repositories = new ConcurrentHashMap<>();

    /** Use {@link #builder()} instead. */
    TulparRedis(RedisConnectionManager connectionManager, ExecutorService executor, Logger logger) {
        this.connectionManager = connectionManager;
        this.executor = executor;
        this.logger = logger;

        this.strings = new StringOperations(connectionManager, executor);
        this.hashes = new HashOperations(connectionManager, executor);
        this.lists = new ListOperations(connectionManager, executor);
        this.sets = new SetOperations(connectionManager, executor);
        this.sortedSets = new SortedSetOperations(connectionManager, executor);
        this.keys = new KeyOperations(connectionManager, executor);
        this.pubSub = new TulparPubSub(connectionManager, logger);
    }

    public static TulparRedisBuilder builder() {
        return new TulparRedisBuilder();
    }

    // ==================== Operation Accessors ====================

    public StringOperations strings() {
        return strings;
    }

    public HashOperations hashes() {
        return hashes;
    }

    public ListOperations lists() {
        return lists;
    }

    public SetOperations sets() {
        return sets;
    }

    public SortedSetOperations sortedSets() {
        return sortedSets;
    }

    public KeyOperations keys() {
        return keys;
    }

    public TulparPubSub pubSub() {
        return pubSub;
    }

    /** The default cache namespace ({@code "cache"}). */
    public TulparCache cache() {
        return cache("cache");
    }

    /** A cache scoped to its own namespace, so unrelated features don't collide on key names. */
    public TulparCache cache(String namespace) {
        return caches.computeIfAbsent(namespace, ns -> new TulparCache(connectionManager, executor, ns));
    }

    /** Creates a new distributed lock handle for the given key. Call {@link RedisDistributedLock#tryLock} to acquire it. */
    public RedisDistributedLock newLock(String key) {
        return new RedisDistributedLock(connectionManager, key);
    }

    /**
     * Repository for a {@code @RedisEntity}-annotated class, mirroring
     * {@code TulparDatabase.repository(Class)} — annotate a POJO once with
     * {@code @RedisEntity}/{@code @RedisId} and get save/find/delete for
     * free instead of hand-rolling JSON keys through {@link #strings()}.
     */
    @SuppressWarnings("unchecked")
    public <T, ID> RedisRepository<T, ID> repository(Class<T> entityClass) {
        return (RedisRepository<T, ID>) repositories.computeIfAbsent(entityClass,
                clazz -> new RedisRepository<>(connectionManager, executor, clazz));
    }

    // ==================== Connection Info ====================

    public boolean isConnected() {
        return connectionManager.isConnected();
    }

    public int getActiveConnections() {
        return connectionManager.getActiveConnections();
    }

    public int getIdleConnections() {
        return connectionManager.getIdleConnections();
    }

    // ==================== Lifecycle ====================

    /** Closes all pub/sub subscriptions, the connection pool, and the async executor. */
    public void shutdown() {
        pubSub.shutdown();
        connectionManager.disconnect();

        executor.shutdown();
        try {
            if (!executor.awaitTermination(5, TimeUnit.SECONDS)) {
                executor.shutdownNow();
            }
        } catch (InterruptedException e) {
            executor.shutdownNow();
            Thread.currentThread().interrupt();
        }

        logger.info("[TulparRedis] Shutdown complete");
    }
}
