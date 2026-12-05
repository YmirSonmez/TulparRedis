package com.tulparmc.tulparredis.operations;

import com.tulparmc.tulparredis.core.RedisConnectionManager;
import redis.clients.jedis.UnifiedJedis;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;

/** Hash commands ({@code HSET}, {@code HGET}, {@code HGETALL}, ...). */
public class HashOperations {

    private final RedisConnectionManager connectionManager;
    private final ExecutorService executor;

    public HashOperations(RedisConnectionManager connectionManager, ExecutorService executor) {
        this.connectionManager = connectionManager;
        this.executor = executor;
    }

    public long set(String key, String field, String text) {
        UnifiedJedis jedis = connectionManager.client();
        return jedis.hset(connectionManager.key(key), field, text);
    }

    public long setAll(String key, Map<String, String> fields) {
        UnifiedJedis jedis = connectionManager.client();
        jedis.hset(connectionManager.key(key), fields);
        return fields.size();
    }

    public String get(String key, String field) {
        UnifiedJedis jedis = connectionManager.client();
        return jedis.hget(connectionManager.key(key), field);
    }

    public CompletableFuture<String> getAsync(String key, String field) {
        return CompletableFuture.supplyAsync(() -> get(key, field), executor);
    }

    public Map<String, String> getAll(String key) {
        UnifiedJedis jedis = connectionManager.client();
        return jedis.hgetAll(connectionManager.key(key));
    }

    public CompletableFuture<Map<String, String>> getAllAsync(String key) {
        return CompletableFuture.supplyAsync(() -> getAll(key), executor);
    }

    public long delete(String key, String... fields) {
        UnifiedJedis jedis = connectionManager.client();
        return jedis.hdel(connectionManager.key(key), fields);
    }

    public boolean exists(String key, String field) {
        UnifiedJedis jedis = connectionManager.client();
        return jedis.hexists(connectionManager.key(key), field);
    }

    public long incrementBy(String key, String field, long delta) {
        UnifiedJedis jedis = connectionManager.client();
        return jedis.hincrBy(connectionManager.key(key), field, delta);
    }

    public Set<String> keys(String key) {
        UnifiedJedis jedis = connectionManager.client();
        return jedis.hkeys(connectionManager.key(key));
    }

    public List<String> values(String key) {
        UnifiedJedis jedis = connectionManager.client();
        return jedis.hvals(connectionManager.key(key));
    }

    public long size(String key) {
        UnifiedJedis jedis = connectionManager.client();
        return jedis.hlen(connectionManager.key(key));
    }
}
