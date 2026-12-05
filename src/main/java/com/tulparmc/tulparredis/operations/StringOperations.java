package com.tulparmc.tulparredis.operations;

import com.tulparmc.tulparredis.core.RedisConnectionManager;
import redis.clients.jedis.UnifiedJedis;
import redis.clients.jedis.params.SetParams;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;

/**
 * Simple string/value commands ({@code GET}, {@code SET}, {@code INCR}, ...).
 *
 * <p>Every method has a synchronous form and an {@code *Async} form returning
 * a {@link CompletableFuture}, so callers can pick whichever fits — most
 * Minecraft plugin code that touches the main thread should stick to the
 * async variants.
 */
public class StringOperations {

    private final RedisConnectionManager connectionManager;
    private final ExecutorService executor;

    public StringOperations(RedisConnectionManager connectionManager, ExecutorService executor) {
        this.connectionManager = connectionManager;
        this.executor = executor;
    }

    public String get(String key) {
        UnifiedJedis jedis = connectionManager.client();
        return jedis.get(connectionManager.key(key));
    }

    public CompletableFuture<String> getAsync(String key) {
        return CompletableFuture.supplyAsync(() -> get(key), executor);
    }

    public String set(String key, String text) {
        UnifiedJedis jedis = connectionManager.client();
        return jedis.set(connectionManager.key(key), text);
    }

    public CompletableFuture<String> setAsync(String key, String text) {
        return CompletableFuture.supplyAsync(() -> set(key, text), executor);
    }

    /** Set with an expiration, in seconds. */
    public String setex(String key, String text, long ttlSeconds) {
        UnifiedJedis jedis = connectionManager.client();
        return jedis.set(connectionManager.key(key), text, SetParams.setParams().ex(ttlSeconds));
    }

    public CompletableFuture<String> setexAsync(String key, String text, long ttlSeconds) {
        return CompletableFuture.supplyAsync(() -> setex(key, text, ttlSeconds), executor);
    }

    /** {@code SET key value NX} — only sets if the key does not already exist. */
    public boolean setIfAbsent(String key, String text) {
        UnifiedJedis jedis = connectionManager.client();
        String result = jedis.set(connectionManager.key(key), text, SetParams.setParams().nx());
        return "OK".equals(result);
    }

    /** {@code SET key value NX PX ttlMillis} — only sets if absent, with a TTL. */
    public boolean setIfAbsent(String key, String text, long ttlMillis) {
        UnifiedJedis jedis = connectionManager.client();
        String result = jedis.set(connectionManager.key(key), text, SetParams.setParams().nx().px(ttlMillis));
        return "OK".equals(result);
    }

    public boolean exists(String key) {
        UnifiedJedis jedis = connectionManager.client();
        return jedis.exists(connectionManager.key(key));
    }

    public long delete(String... keys) {
        UnifiedJedis jedis = connectionManager.client();
        return jedis.del(prefixAll(keys));
    }

    public CompletableFuture<Long> deleteAsync(String... keys) {
        return CompletableFuture.supplyAsync(() -> delete(keys), executor);
    }

    public long increment(String key) {
        UnifiedJedis jedis = connectionManager.client();
        return jedis.incr(connectionManager.key(key));
    }

    public long incrementBy(String key, long delta) {
        UnifiedJedis jedis = connectionManager.client();
        return jedis.incrBy(connectionManager.key(key), delta);
    }

    public long decrement(String key) {
        UnifiedJedis jedis = connectionManager.client();
        return jedis.decr(connectionManager.key(key));
    }

    public long decrementBy(String key, long delta) {
        UnifiedJedis jedis = connectionManager.client();
        return jedis.decrBy(connectionManager.key(key), delta);
    }

    /** Set (or refresh) a key's expiration, in seconds. Returns false if the key doesn't exist. */
    public boolean expire(String key, long ttlSeconds) {
        UnifiedJedis jedis = connectionManager.client();
        return jedis.expire(connectionManager.key(key), ttlSeconds) == 1L;
    }

    /** Remaining TTL in seconds, or -1 if no expiry, or -2 if the key doesn't exist. */
    public long ttl(String key) {
        UnifiedJedis jedis = connectionManager.client();
        return jedis.ttl(connectionManager.key(key));
    }

    private String[] prefixAll(String... keys) {
        String[] prefixed = new String[keys.length];
        for (int i = 0; i < keys.length; i++) {
            prefixed[i] = connectionManager.key(keys[i]);
        }
        return prefixed;
    }
}
