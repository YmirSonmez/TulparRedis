package com.tulparmc.tulparredis.lock;

import com.tulparmc.tulparredis.core.RedisConnectionManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import redis.clients.jedis.UnifiedJedis;
import redis.clients.jedis.params.SetParams;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RedisDistributedLockTest {

    @Mock
    private RedisConnectionManager connectionManager;

    @Mock
    private UnifiedJedis jedis;

    private RedisDistributedLock lock;

    @BeforeEach
    void setUp() {
        when(connectionManager.key(anyString())).thenAnswer(inv -> "p:" + inv.getArgument(0));
        lock = new RedisDistributedLock(connectionManager, "arena:build-42");
    }

    @Test
    void tryLockSucceedsWhenSetNxIsApplied() {
        when(connectionManager.client()).thenReturn(jedis);
        when(jedis.set(eq("p:lock:arena:build-42"), anyString(), any(SetParams.class))).thenReturn("OK");

        assertTrue(lock.tryLock(10_000));
        assertTrue(lock.isLocked());
    }

    @Test
    void tryLockFailsWhenTheKeyIsAlreadyHeld() {
        when(connectionManager.client()).thenReturn(jedis);
        when(jedis.set(eq("p:lock:arena:build-42"), anyString(), any(SetParams.class))).thenReturn(null);

        assertFalse(lock.tryLock(10_000));
        assertFalse(lock.isLocked());
    }

    @Test
    void unlockRunsTheCompareAndDeleteScriptOnlyWhenHeld() {
        when(connectionManager.client()).thenReturn(jedis);
        when(jedis.set(eq("p:lock:arena:build-42"), anyString(), any(SetParams.class))).thenReturn("OK");
        lock.tryLock(10_000);

        when(jedis.eval(anyString(), anyList(), anyList())).thenReturn(1L);

        assertTrue(lock.unlock());
        assertFalse(lock.isLocked());
        verify(jedis).eval(anyString(), eq(List.of("p:lock:arena:build-42")), anyList());
    }

    @Test
    void unlockIsANoOpWhenTheLockWasNeverAcquired() {
        assertFalse(lock.unlock());
        verifyNoInteractions(jedis);
    }

    @Test
    void unlockReportsFalseWhenTheScriptFindsTheKeyAlreadyGone() {
        when(connectionManager.client()).thenReturn(jedis);
        when(jedis.set(eq("p:lock:arena:build-42"), anyString(), any(SetParams.class))).thenReturn("OK");
        lock.tryLock(10_000);

        when(jedis.eval(anyString(), anyList(), anyList())).thenReturn(0L);

        assertFalse(lock.unlock());
    }
}
