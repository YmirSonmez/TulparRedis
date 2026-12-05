package com.tulparmc.tulparredis.repository;

import com.tulparmc.tulparredis.annotation.RedisEntity;
import com.tulparmc.tulparredis.annotation.RedisId;
import com.tulparmc.tulparredis.annotation.RedisIgnore;
import com.tulparmc.tulparredis.core.RedisConnectionManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import redis.clients.jedis.UnifiedJedis;
import redis.clients.jedis.params.SetParams;
import redis.clients.jedis.params.ScanParams;
import redis.clients.jedis.resps.ScanResult;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.Executors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RedisRepositoryTest {

    @RedisEntity("clan")
    static class ClanCache {
        @RedisId
        UUID clanId;
        String tag;
        @RedisIgnore
        transient int cachedMemberCountView;

        ClanCache() {
        }

        ClanCache(UUID clanId, String tag) {
            this.clanId = clanId;
            this.tag = tag;
        }
    }

    static class NotAnEntity {
        String value;
    }

    @RedisEntity("broken")
    static class NoIdEntity {
        String value;
    }

    @Mock
    private RedisConnectionManager connectionManager;

    @Mock
    private UnifiedJedis jedis;

    private RedisRepository<ClanCache, UUID> repository;
    private UUID clanId;

    @BeforeEach
    void setUp() {
        clanId = UUID.randomUUID();
        // Not every test in this class reaches a call to connectionManager.key(...) (the
        // metadata-validation-failure tests fail during construction, before any Redis call) -
        // lenient() so strict stubbing doesn't flag this shared stub as unused there.
        lenient().when(connectionManager.key(anyString())).thenAnswer(inv -> "p:" + inv.getArgument(0));
        repository = new RedisRepository<>(connectionManager, Executors.newSingleThreadExecutor(), ClanCache.class);
    }

    @Test
    void saveWritesJsonUnderKeyspaceAndIdWithoutExpiryByDefault() {
        when(connectionManager.client()).thenReturn(jedis);

        repository.save(new ClanCache(clanId, "TLP"));

        verify(jedis).set(eq("p:clan:" + clanId), eq("{\"clanId\":\"" + clanId + "\",\"tag\":\"TLP\"}"));
    }

    @Test
    void findByIdDeserializesTheStoredJson() {
        when(connectionManager.client()).thenReturn(jedis);
        when(jedis.get("p:clan:" + clanId))
                .thenReturn("{\"clanId\":\"" + clanId + "\",\"tag\":\"TLP\"}");

        Optional<ClanCache> found = repository.findById(clanId);

        assertTrue(found.isPresent());
        assertEquals("TLP", found.get().tag);
        assertEquals(clanId, found.get().clanId);
    }

    @Test
    void findByIdReturnsEmptyOnAMiss() {
        when(connectionManager.client()).thenReturn(jedis);
        when(jedis.get("p:clan:" + clanId)).thenReturn(null);

        assertFalse(repository.findById(clanId).isPresent());
    }

    @Test
    void deleteByIdReportsWhetherAKeyWasActuallyRemoved() {
        when(connectionManager.client()).thenReturn(jedis);
        when(jedis.del("p:clan:" + clanId)).thenReturn(1L);

        assertTrue(repository.deleteById(clanId));
    }

    @Test
    void respectsTtlSecondsFromTheAnnotation() {
        when(connectionManager.client()).thenReturn(jedis);

        RedisRepository<TtlEntity, String> ttlRepository =
                new RedisRepository<>(connectionManager, Executors.newSingleThreadExecutor(), TtlEntity.class);
        ttlRepository.save(new TtlEntity("session-1"));

        verify(jedis).set(eq("p:session:session-1"), anyString(), eq(SetParams.setParams().ex(60L)));
    }

    @RedisEntity(value = "session", ttlSeconds = 60)
    static class TtlEntity {
        @RedisId
        String id;

        TtlEntity(String id) {
            this.id = id;
        }
    }

    @Test
    void findAllFollowsTheScanCursorAndSkipsExpiredKeys() {
        when(connectionManager.client()).thenReturn(jedis);
        when(connectionManager.key("clan:*")).thenReturn("p:clan:*");

        UUID other = UUID.randomUUID();
        when(jedis.scan(eq(ScanParams.SCAN_POINTER_START), any(ScanParams.class)))
                .thenReturn(new ScanResult<>("0", List.of("p:clan:" + clanId, "p:clan:" + other)));
        when(jedis.get("p:clan:" + clanId)).thenReturn("{\"clanId\":\"" + clanId + "\",\"tag\":\"TLP\"}");
        when(jedis.get("p:clan:" + other)).thenReturn(null); // expired between SCAN and GET

        List<ClanCache> all = repository.findAll();

        assertEquals(1, all.size());
        assertEquals("TLP", all.get(0).tag);
    }

    @Test
    void constructingARepositoryForAClassWithoutRedisEntityFails() {
        assertThrows(IllegalArgumentException.class,
                () -> new RedisRepository<>(connectionManager, Executors.newSingleThreadExecutor(), NotAnEntity.class));
    }

    @Test
    void constructingARepositoryForAnEntityWithoutRedisIdFails() {
        assertThrows(IllegalStateException.class,
                () -> new RedisRepository<>(connectionManager, Executors.newSingleThreadExecutor(), NoIdEntity.class));
    }
}
