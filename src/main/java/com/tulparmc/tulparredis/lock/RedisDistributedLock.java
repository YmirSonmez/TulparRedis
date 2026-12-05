package com.tulparmc.tulparredis.lock;

import com.tulparmc.tulparredis.core.RedisConnectionManager;
import redis.clients.jedis.UnifiedJedis;
import redis.clients.jedis.params.SetParams;

import java.util.Collections;
import java.util.UUID;

/**
 * Simple cross-server mutual exclusion lock backed by {@code SET key token NX PX ttl}.
 *
 * <p>
 * Each instance holds its own random token, so only the instance that
 * acquired the lock can release it (a compare-and-delete Lua script guards
 * {@link #unlock()} against releasing a lock some other holder now owns
 * after this instance's TTL expired).
 * </p>
 *
 * <pre>{@code
 * RedisDistributedLock lock = tulparRedis.newLock("arena:build-42");
 * if (lock.tryLock(10_000)) {
 *     try {
 *         // critical section
 *     } finally {
 *         lock.unlock();
 *     }
 * }
 * }</pre>
 */
public class RedisDistributedLock {

    private static final String UNLOCK_SCRIPT =
            "if redis.call('get', KEYS[1]) == ARGV[1] then return redis.call('del', KEYS[1]) else return 0 end";

    private final RedisConnectionManager connectionManager;
    private final String lockKey;
    private final String token;
    private volatile boolean locked = false;

    public RedisDistributedLock(RedisConnectionManager connectionManager, String key) {
        this.connectionManager = connectionManager;
        this.lockKey = connectionManager.key("lock:" + key);
        this.token = UUID.randomUUID().toString();
    }

    /** Attempts to acquire the lock once, without waiting. */
    public boolean tryLock(long ttlMillis) {
        UnifiedJedis jedis = connectionManager.client();
        String result = jedis.set(lockKey, token, SetParams.setParams().nx().px(ttlMillis));
        locked = "OK".equals(result);
        return locked;
    }

    /**
     * Attempts to acquire the lock, retrying with a short backoff until it
     * succeeds or {@code waitMillis} elapses.
     */
    public boolean tryLock(long ttlMillis, long waitMillis) throws InterruptedException {
        long deadline = System.currentTimeMillis() + waitMillis;
        while (true) {
            if (tryLock(ttlMillis)) {
                return true;
            }
            if (System.currentTimeMillis() >= deadline) {
                return false;
            }
            Thread.sleep(Math.min(50L, Math.max(1L, deadline - System.currentTimeMillis())));
        }
    }

    /**
     * Releases the lock, but only if it's still held by this instance (its
     * token still matches). Returns false if the lock had already expired or
     * was never acquired.
     */
    public boolean unlock() {
        if (!locked) {
            return false;
        }
        UnifiedJedis jedis = connectionManager.client();
        Object result = jedis.eval(UNLOCK_SCRIPT, Collections.singletonList(lockKey), Collections.singletonList(token));
        locked = false;
        return (result instanceof Long) && (Long) result == 1L;
    }

    public boolean isLocked() {
        return locked;
    }
}
