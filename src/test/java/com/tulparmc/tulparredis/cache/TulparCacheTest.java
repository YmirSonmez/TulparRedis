package com.tulparmc.tulparredis.cache;

import com.tulparmc.tulparredis.core.RedisConnectionManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import redis.clients.jedis.UnifiedJedis;
import redis.clients.jedis.params.SetParams;

import java.util.Optional;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TulparCacheTest {

    private record PlayerProfile(String name, int level) {
    }

    @Mock
    private RedisConnectionManager connectionManager;

    @Mock
    private UnifiedJedis jedis;

    private TulparCache cache;

    @BeforeEach
    void setUp() {
        cache = new TulparCache(connectionManager, Executors.newSingleThreadExecutor(), "profiles");
        when(connectionManager.client()).thenReturn(jedis);
        when(connectionManager.key(anyString())).thenAnswer(inv -> "p:" + inv.getArgument(0));
    }

    @Test
    void putSerializesTheValueAsJsonUnderTheNamespace() {
        cache.put("uuid-1", new PlayerProfile("Deniz", 42), 60);

        verify(jedis).set(eq("p:profiles:uuid-1"), eq("{\"name\":\"Deniz\",\"level\":42}"), eq(SetParams.setParams().ex(60L)));
    }

    @Test
    void getDeserializesBackIntoTheRequestedType() {
        when(jedis.get("p:profiles:uuid-1")).thenReturn("{\"name\":\"Deniz\",\"level\":42}");

        Optional<PlayerProfile> result = cache.get("uuid-1", PlayerProfile.class);

        assertTrue(result.isPresent());
        assertEquals(new PlayerProfile("Deniz", 42), result.get());
    }

    @Test
    void getReturnsEmptyOnAMiss() {
        when(jedis.get("p:profiles:uuid-1")).thenReturn(null);

        assertFalse(cache.get("uuid-1", PlayerProfile.class).isPresent());
    }

    @Test
    void getOrComputeOnlyInvokesTheLoaderOnAMiss() {
        when(jedis.get("p:profiles:uuid-1")).thenReturn(null, "{\"name\":\"Deniz\",\"level\":1}");
        AtomicInteger loaderCalls = new AtomicInteger();

        PlayerProfile first = cache.getOrCompute("uuid-1", 60, PlayerProfile.class, () -> {
            loaderCalls.incrementAndGet();
            return new PlayerProfile("Deniz", 1);
        });
        PlayerProfile second = cache.getOrCompute("uuid-1", 60, PlayerProfile.class, () -> {
            loaderCalls.incrementAndGet();
            return new PlayerProfile("Someone else", 99);
        });

        assertEquals(new PlayerProfile("Deniz", 1), first);
        assertEquals(new PlayerProfile("Deniz", 1), second);
        assertEquals(1, loaderCalls.get());
    }
}
