package com.tulparmc.tulparredis.config;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RedisConfigTest {

    @Test
    void defaultsAreSensibleForALocalDevRedis() {
        RedisConfig config = RedisConfig.builder().build();

        assertEquals("localhost", config.getHost());
        assertEquals(6379, config.getPort());
        assertEquals(0, config.getDatabase());
        assertFalse(config.isSsl());
        assertEquals("", config.getKeyPrefix());
        assertFalse(config.hasPassword());
    }

    @Test
    void hasPasswordReflectsWhetherAPasswordWasSet() {
        RedisConfig withPassword = RedisConfig.builder().password("secret").build();
        assertTrue(withPassword.hasPassword());

        RedisConfig withoutPassword = RedisConfig.builder().password("").build();
        assertFalse(withoutPassword.hasPassword());
    }

    @Test
    void poolSettingsHaveDefaults() {
        RedisConfig.PoolSettings pool = RedisConfig.builder().build().getPool();

        assertEquals(16, pool.getMaxTotal());
        assertEquals(8, pool.getMaxIdle());
        assertEquals(2, pool.getMinIdle());
        assertTrue(pool.isTestOnBorrow());
    }
}
