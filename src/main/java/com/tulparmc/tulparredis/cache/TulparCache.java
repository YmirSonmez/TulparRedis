package com.tulparmc.tulparredis.cache;

import com.google.gson.Gson;
import com.tulparmc.tulparredis.core.RedisConnectionManager;
import redis.clients.jedis.UnifiedJedis;
import redis.clients.jedis.params.SetParams;

import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.function.Supplier;

/**
 * Comfortable get/put/compute cache on top of Redis strings, serializing
 * arbitrary values to JSON. Meant for the common "cache a small object with a
 * TTL" case — for full control over the wire format use
 * {@link com.tulparmc.tulparredis.operations.StringOperations} directly.
 */
public class TulparCache {

    private final RedisConnectionManager connectionManager;
    private final ExecutorService executor;
    private final Gson gson;
    private final String namespace;

    public TulparCache(RedisConnectionManager connectionManager, ExecutorService executor, String namespace) {
        this.connectionManager = connectionManager;
        this.executor = executor;
        this.gson = new Gson();
        this.namespace = (namespace == null || namespace.isEmpty()) ? "" : namespace + ":";
    }

    public <T> void put(String key, T item) {
        UnifiedJedis jedis = connectionManager.client();
        jedis.set(connectionManager.key(namespace + key), gson.toJson(item));
    }

    public <T> void put(String key, T item, long ttlSeconds) {
        UnifiedJedis jedis = connectionManager.client();
        jedis.set(connectionManager.key(namespace + key), gson.toJson(item), SetParams.setParams().ex(ttlSeconds));
    }

    public <T> CompletableFuture<Void> putAsync(String key, T item, long ttlSeconds) {
        return CompletableFuture.runAsync(() -> put(key, item, ttlSeconds), executor);
    }

    public <T> Optional<T> get(String key, Class<T> type) {
        UnifiedJedis jedis = connectionManager.client();
        String raw = jedis.get(connectionManager.key(namespace + key));
        if (raw == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(gson.fromJson(raw, type));
    }

    public <T> CompletableFuture<Optional<T>> getAsync(String key, Class<T> type) {
        return CompletableFuture.supplyAsync(() -> get(key, type), executor);
    }

    /**
     * Returns the cached value, or computes it with {@code loader}, stores it
     * with the given TTL, and returns it. {@code loader} runs synchronously on
     * the calling thread on a cache miss — use {@link #getOrComputeAsync} to
     * push that off-thread.
     */
    public <T> T getOrCompute(String key, long ttlSeconds, Class<T> type, Supplier<T> loader) {
        Optional<T> cached = get(key, type);
        if (cached.isPresent()) {
            return cached.get();
        }
        T item = loader.get();
        put(key, item, ttlSeconds);
        return item;
    }

    public <T> CompletableFuture<T> getOrComputeAsync(String key, long ttlSeconds, Class<T> type, Supplier<T> loader) {
        return CompletableFuture.supplyAsync(() -> getOrCompute(key, ttlSeconds, type, loader), executor);
    }

    public void invalidate(String key) {
        UnifiedJedis jedis = connectionManager.client();
        jedis.del(connectionManager.key(namespace + key));
    }

    public boolean exists(String key) {
        UnifiedJedis jedis = connectionManager.client();
        return jedis.exists(connectionManager.key(namespace + key));
    }

    /** Refreshes a key's TTL without touching its value. Returns false if the key doesn't exist. */
    public boolean touch(String key, long ttlSeconds) {
        UnifiedJedis jedis = connectionManager.client();
        return jedis.expire(connectionManager.key(namespace + key), ttlSeconds) == 1L;
    }

    /** Stores the value only if the key is absent, with a TTL — useful for cache stampede guards. */
    public <T> boolean putIfAbsent(String key, T item, long ttlSeconds) {
        UnifiedJedis jedis = connectionManager.client();
        String result = jedis.set(connectionManager.key(namespace + key), gson.toJson(item),
                SetParams.setParams().nx().ex(ttlSeconds));
        return "OK".equals(result);
    }
}
