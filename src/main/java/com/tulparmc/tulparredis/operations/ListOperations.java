package com.tulparmc.tulparredis.operations;

import com.tulparmc.tulparredis.core.RedisConnectionManager;
import redis.clients.jedis.UnifiedJedis;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;

/** List commands ({@code LPUSH}, {@code RPUSH}, {@code LRANGE}, ...). */
public class ListOperations {

    private final RedisConnectionManager connectionManager;
    private final ExecutorService executor;

    public ListOperations(RedisConnectionManager connectionManager, ExecutorService executor) {
        this.connectionManager = connectionManager;
        this.executor = executor;
    }

    public long leftPush(String key, String... values) {
        UnifiedJedis jedis = connectionManager.client();
        return jedis.lpush(connectionManager.key(key), values);
    }

    public long rightPush(String key, String... values) {
        UnifiedJedis jedis = connectionManager.client();
        return jedis.rpush(connectionManager.key(key), values);
    }

    public CompletableFuture<Long> rightPushAsync(String key, String... values) {
        return CompletableFuture.supplyAsync(() -> rightPush(key, values), executor);
    }

    public String leftPop(String key) {
        UnifiedJedis jedis = connectionManager.client();
        return jedis.lpop(connectionManager.key(key));
    }

    public String rightPop(String key) {
        UnifiedJedis jedis = connectionManager.client();
        return jedis.rpop(connectionManager.key(key));
    }

    /** Inclusive range; use 0, -1 for the whole list. */
    public List<String> range(String key, long start, long end) {
        UnifiedJedis jedis = connectionManager.client();
        return jedis.lrange(connectionManager.key(key), start, end);
    }

    public CompletableFuture<List<String>> rangeAsync(String key, long start, long end) {
        return CompletableFuture.supplyAsync(() -> range(key, start, end), executor);
    }

    public long size(String key) {
        UnifiedJedis jedis = connectionManager.client();
        return jedis.llen(connectionManager.key(key));
    }

    public long remove(String key, long count, String text) {
        UnifiedJedis jedis = connectionManager.client();
        return jedis.lrem(connectionManager.key(key), count, text);
    }

    /** Trims the list so only the given inclusive range remains. */
    public void trim(String key, long start, long end) {
        UnifiedJedis jedis = connectionManager.client();
        jedis.ltrim(connectionManager.key(key), start, end);
    }
}
