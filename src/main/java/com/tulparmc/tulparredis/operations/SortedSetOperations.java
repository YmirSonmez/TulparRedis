package com.tulparmc.tulparredis.operations;

import com.tulparmc.tulparredis.core.RedisConnectionManager;
import redis.clients.jedis.UnifiedJedis;
import redis.clients.jedis.params.ZRangeParams;

import java.util.List;
import java.util.concurrent.ExecutorService;

/** Sorted set commands ({@code ZADD}, {@code ZRANGE}, {@code ZSCORE}, ...) — handy for leaderboards. */
public class SortedSetOperations {

    private final RedisConnectionManager connectionManager;
    private final ExecutorService executor;

    public SortedSetOperations(RedisConnectionManager connectionManager, ExecutorService executor) {
        this.connectionManager = connectionManager;
        this.executor = executor;
    }

    public long add(String key, double score, String member) {
        UnifiedJedis jedis = connectionManager.client();
        return jedis.zadd(connectionManager.key(key), score, member);
    }

    public double incrementScore(String key, String member, double delta) {
        UnifiedJedis jedis = connectionManager.client();
        return jedis.zincrby(connectionManager.key(key), delta, member);
    }

    /** Members in ascending score order, by rank (inclusive); use 0, -1 for the whole set. */
    public List<String> range(String key, long start, long end) {
        UnifiedJedis jedis = connectionManager.client();
        return jedis.zrange(connectionManager.key(key), start, end);
    }

    /** Members in descending score order (highest first) — the common "leaderboard top N" query. */
    public List<String> reverseRange(String key, long start, long end) {
        UnifiedJedis jedis = connectionManager.client();
        return jedis.zrange(connectionManager.key(key), ZRangeParams.zrangeParams(start, end).rev());
    }

    public List<String> rangeByScore(String key, double min, double max) {
        UnifiedJedis jedis = connectionManager.client();
        return jedis.zrange(connectionManager.key(key), ZRangeParams.zrangeByScoreParams(min, max));
    }

    /** Null if the member doesn't exist in the set. */
    public Double score(String key, String member) {
        UnifiedJedis jedis = connectionManager.client();
        return jedis.zscore(connectionManager.key(key), member);
    }

    /** 0-based rank by ascending score, or null if the member doesn't exist. */
    public Long rank(String key, String member) {
        UnifiedJedis jedis = connectionManager.client();
        return jedis.zrank(connectionManager.key(key), member);
    }

    public long remove(String key, String... members) {
        UnifiedJedis jedis = connectionManager.client();
        return jedis.zrem(connectionManager.key(key), members);
    }

    public long size(String key) {
        UnifiedJedis jedis = connectionManager.client();
        return jedis.zcard(connectionManager.key(key));
    }
}
