package com.tulparmc.tulparredis.operations;

import com.tulparmc.tulparredis.core.RedisConnectionManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import redis.clients.jedis.UnifiedJedis;
import redis.clients.jedis.params.ScanParams;
import redis.clients.jedis.resps.ScanResult;

import java.util.List;
import java.util.Set;
import java.util.concurrent.Executors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class KeyOperationsTest {

    @Mock
    private RedisConnectionManager connectionManager;

    @Mock
    private UnifiedJedis jedis;

    private KeyOperations ops;

    @BeforeEach
    void setUp() {
        ops = new KeyOperations(connectionManager, Executors.newSingleThreadExecutor());
        when(connectionManager.client()).thenReturn(jedis);
        when(connectionManager.key(anyString())).thenAnswer(inv -> "p:" + inv.getArgument(0));
    }

    @Test
    void scanFollowsTheCursorUntilItReturnsToZero() {
        when(jedis.scan(eq(ScanParams.SCAN_POINTER_START), any(ScanParams.class)))
                .thenReturn(new ScanResult<>("5", List.of("p:session:a", "p:session:b")));
        when(jedis.scan(eq("5"), any(ScanParams.class)))
                .thenReturn(new ScanResult<>("0", List.of("p:session:c")));

        Set<String> found = ops.scan("session:*");

        assertEquals(Set.of("p:session:a", "p:session:b", "p:session:c"), found);
    }

    @Test
    void ttlReturnsMinusTwoForAMissingKey() {
        when(jedis.ttl("p:missing")).thenReturn(-2L);

        assertEquals(-2L, ops.ttl("missing"));
    }
}
