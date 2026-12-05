package com.tulparmc.tulparredis.operations;

import com.tulparmc.tulparredis.core.RedisConnectionManager;
import redis.clients.jedis.UnifiedJedis;

import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;

/** Set commands ({@code SADD}, {@code SMEMBERS}, {@code SISMEMBER}, ...). */
public class SetOperations {

    private final RedisConnectionManager connectionManager;
    private final ExecutorService executor;

    public SetOperations(RedisConnectionManager connectionManager, ExecutorService executor) {
        this.connectionManager = connectionManager;
        this.executor = executor;
    }

    public long add(String key, String... members) {
        UnifiedJedis jedis = connectionManager.client();
        return jedis.sadd(connectionManager.key(key), members);
    }

    public long remove(String key, String... members) {
        UnifiedJedis jedis = connectionManager.client();
        return jedis.srem(connectionManager.key(key), members);
    }

    public Set<String> members(String key) {
        UnifiedJedis jedis = connectionManager.client();
        return jedis.smembers(connectionManager.key(key));
    }

    public CompletableFuture<Set<String>> membersAsync(String key) {
        return CompletableFuture.supplyAsync(() -> members(key), executor);
    }

    public boolean isMember(String key, String member) {
        UnifiedJedis jedis = connectionManager.client();
        return jedis.sismember(connectionManager.key(key), member);
    }

    public long size(String key) {
        UnifiedJedis jedis = connectionManager.client();
        return jedis.scard(connectionManager.key(key));
    }
}
