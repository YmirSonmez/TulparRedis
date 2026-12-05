package com.tulparmc.tulparredis.operations;

import com.tulparmc.tulparredis.core.RedisConnectionManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import redis.clients.jedis.UnifiedJedis;
import redis.clients.jedis.params.SetParams;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StringOperationsTest {

    @Mock
    private RedisConnectionManager connectionManager;

    @Mock
    private UnifiedJedis jedis;

    private ExecutorService executor;
    private StringOperations ops;

    @BeforeEach
    void setUp() {
        executor = Executors.newSingleThreadExecutor();
        ops = new StringOperations(connectionManager, executor);
        when(connectionManager.client()).thenReturn(jedis);
        // Every operation prefixes the raw key through the connection manager.
        when(connectionManager.key(anyString())).thenAnswer(inv -> "p:" + inv.getArgument(0));
    }

    @AfterEach
    void tearDown() throws InterruptedException {
        executor.shutdown();
        executor.awaitTermination(2, TimeUnit.SECONDS);
    }

    @Test
    void getAppliesTheKeyPrefix() {
        when(jedis.get("p:foo")).thenReturn("bar");

        assertEquals("bar", ops.get("foo"));
    }

    @Test
    void setAppliesTheKeyPrefix() {
        when(jedis.set("p:foo", "bar")).thenReturn("OK");

        assertEquals("OK", ops.set("foo", "bar"));
    }

    @Test
    void getAsyncReturnsTheSameValueAsGet() throws Exception {
        when(jedis.get("p:foo")).thenReturn("bar");

        assertEquals("bar", ops.getAsync("foo").get(2, TimeUnit.SECONDS));
    }

    @Test
    void setIfAbsentUsesNxAndReportsWhetherItWasApplied() {
        when(jedis.set(eq("p:foo"), eq("bar"), any(SetParams.class))).thenReturn("OK");
        assertTrue(ops.setIfAbsent("foo", "bar"));

        when(jedis.set(eq("p:taken"), eq("bar"), any(SetParams.class))).thenReturn(null);
        assertFalse(ops.setIfAbsent("taken", "bar"));
    }

    @Test
    void incrementReturnsTheNewValue() {
        when(jedis.incr("p:counter")).thenReturn(5L);

        assertEquals(5L, ops.increment("counter"));
    }

    @Test
    void deleteAppliesThePrefixToEveryKey() {
        when(jedis.del("p:a", "p:b")).thenReturn(2L);

        assertEquals(2L, ops.delete("a", "b"));
        verify(jedis).del("p:a", "p:b");
    }
}
