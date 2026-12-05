package com.tulparmc.tulparredis.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks a class as storable through
 * {@link com.tulparmc.tulparredis.TulparRedis#repository(Class)}.
 *
 * <pre>{@code
 * @RedisEntity("clan")
 * public class ClanCache {
 *     @RedisId
 *     private UUID clanId;
 *     private String name;
 *     private String tag;
 * }
 *
 * RedisRepository<ClanCache, UUID> clans = tulparRedis.repository(ClanCache.class);
 * clans.save(clan);
 * clans.findById(clanId);
 * }</pre>
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface RedisEntity {

    /**
     * The keyspace this entity is stored under. An instance with id
     * {@code "abc"} is stored at Redis key {@code "<keyPrefix><value>:abc"}.
     */
    String value();

    /** Expiration applied to every saved instance, in seconds. -1 (default) means no expiry. */
    long ttlSeconds() default -1;
}
