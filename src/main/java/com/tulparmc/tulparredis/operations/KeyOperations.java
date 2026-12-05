package com.tulparmc.tulparredis.operations;

import com.tulparmc.tulparredis.core.RedisConnectionManager;
import redis.clients.jedis.UnifiedJedis;
import redis.clients.jedis.params.ScanParams;
import redis.clients.jedis.resps.ScanResult;

import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ExecutorService;

/** Generic key commands that apply to any value type. */
public class KeyOperations {

    private final RedisConnectionManager connectionManager;
    private final ExecutorService executor;

    public KeyOperations(RedisConnectionManager connectionManager, ExecutorService executor) {
        this.connectionManager = connectionManager;
        this.executor = executor;
    }

    public boolean exists(String key) {
        UnifiedJedis jedis = connectionManager.client();
        return jedis.exists(connectionManager.key(key));
    }

    public long delete(String... keys) {
        UnifiedJedis jedis = connectionManager.client();
        String[] prefixed = new String[keys.length];
        for (int i = 0; i < keys.length; i++) {
            prefixed[i] = connectionManager.key(keys[i]);
        }
        return jedis.del(prefixed);
    }

    public boolean expire(String key, long ttlSeconds) {
        UnifiedJedis jedis = connectionManager.client();
        return jedis.expire(connectionManager.key(key), ttlSeconds) == 1L;
    }

    /** Removes any expiration set on the key. */
    public boolean persist(String key) {
        UnifiedJedis jedis = connectionManager.client();
        return jedis.persist(connectionManager.key(key)) == 1L;
    }

    /** Remaining TTL in seconds, or -1 if no expiry, or -2 if the key doesn't exist. */
    public long ttl(String key) {
        UnifiedJedis jedis = connectionManager.client();
        return jedis.ttl(connectionManager.key(key));
    }

    public String type(String key) {
        UnifiedJedis jedis = connectionManager.client();
        return jedis.type(connectionManager.key(key));
    }

    /**
     * Finds keys matching a glob pattern using {@code SCAN} rather than
     * {@code KEYS}, so it doesn't block the Redis server on large keyspaces.
     * The pattern is matched against the fully-prefixed key; pass e.g.
     * {@code "session:*"} to match keys your own prefix maps to
     * {@code "<prefix>session:*"}.
     */
    public Set<String> scan(String pattern) {
        String prefixedPattern = connectionManager.key(pattern);
        Set<String> found = new HashSet<>();

        UnifiedJedis jedis = connectionManager.client();
        ScanParams params = new ScanParams().match(prefixedPattern).count(200);
        String cursor = ScanParams.SCAN_POINTER_START;

        do {
            ScanResult<String> result = jedis.scan(cursor, params);
            found.addAll(result.getResult());
            cursor = result.getCursor();
        } while (!"0".equals(cursor));

        return found;
    }
}
