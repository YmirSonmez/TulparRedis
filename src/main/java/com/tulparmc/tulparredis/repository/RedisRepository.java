package com.tulparmc.tulparredis.repository;

import com.google.gson.ExclusionStrategy;
import com.google.gson.FieldAttributes;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.tulparmc.tulparredis.annotation.RedisIgnore;
import com.tulparmc.tulparredis.core.RedisConnectionManager;
import redis.clients.jedis.UnifiedJedis;
import redis.clients.jedis.params.SetParams;
import redis.clients.jedis.params.ScanParams;
import redis.clients.jedis.resps.ScanResult;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;

/**
 * Annotation-driven CRUD for a {@code @RedisEntity} class, mirroring
 * {@code TulparDatabase.repository(Class)} on the SQL side so the two
 * subsystems feel the same to use.
 *
 * <p>
 * Entities are serialized whole as JSON under key
 * {@code "<keyspace>:<id>"}. This is a convenience for simple cached
 * objects, not a query engine — for anything needing filtering, joins, or
 * durability guarantees, that data belongs in TulparDatabase instead, with
 * this repository (or {@link com.tulparmc.tulparredis.cache.TulparCache})
 * layered in front of it as a cache.
 * </p>
 *
 * @param <T>  the entity type
 * @param <ID> the type of the field annotated {@code @RedisId}
 */
public class RedisRepository<T, ID> {

    private final RedisConnectionManager connectionManager;
    private final ExecutorService executor;
    private final Gson gson;
    private final Class<T> entityClass;
    private final RedisEntityMetadata<T> metadata;

    public RedisRepository(RedisConnectionManager connectionManager, ExecutorService executor, Class<T> entityClass) {
        this.connectionManager = connectionManager;
        this.executor = executor;
        this.entityClass = entityClass;
        this.metadata = RedisEntityMetadata.of(entityClass);
        this.gson = new GsonBuilder()
                .addSerializationExclusionStrategy(ignoreAnnotatedFields())
                .addDeserializationExclusionStrategy(ignoreAnnotatedFields())
                .create();
    }

    private static ExclusionStrategy ignoreAnnotatedFields() {
        return new ExclusionStrategy() {
            @Override
            public boolean shouldSkipField(FieldAttributes f) {
                return f.getAnnotation(RedisIgnore.class) != null;
            }

            @Override
            public boolean shouldSkipClass(Class<?> clazz) {
                return false;
            }
        };
    }

    public T save(T entity) {
        String key = redisKey(metadata.idOf(entity));
        String json = gson.toJson(entity, entityClass);

        UnifiedJedis jedis = connectionManager.client();
        if (metadata.hasExpiry()) {
            jedis.set(key, json, SetParams.setParams().ex(metadata.ttlSeconds()));
        } else {
            jedis.set(key, json);
        }
        return entity;
    }

    public CompletableFuture<T> saveAsync(T entity) {
        return CompletableFuture.supplyAsync(() -> save(entity), executor);
    }

    public Optional<T> findById(ID id) {
        UnifiedJedis jedis = connectionManager.client();
        String json = jedis.get(redisKey(id));
        if (json == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(gson.fromJson(json, entityClass));
    }

    public CompletableFuture<Optional<T>> findByIdAsync(ID id) {
        return CompletableFuture.supplyAsync(() -> findById(id), executor);
    }

    public boolean existsById(ID id) {
        UnifiedJedis jedis = connectionManager.client();
        return jedis.exists(redisKey(id));
    }

    public boolean deleteById(ID id) {
        UnifiedJedis jedis = connectionManager.client();
        return jedis.del(redisKey(id)) > 0;
    }

    public CompletableFuture<Boolean> deleteByIdAsync(ID id) {
        return CompletableFuture.supplyAsync(() -> deleteById(id), executor);
    }

    /**
     * Loads every stored instance of this entity type. Uses {@code SCAN} under
     * the hood, so it won't block the server, but it's still an O(n) walk of
     * the keyspace — fine for hundreds/thousands of entries (clans, arenas,
     * ...), not meant for high-churn per-player data.
     */
    public List<T> findAll() {
        List<T> results = new ArrayList<>();
        String pattern = connectionManager.key(metadata.keyspace() + ":*");

        UnifiedJedis jedis = connectionManager.client();
        ScanParams params = new ScanParams().match(pattern).count(200);
        String cursor = ScanParams.SCAN_POINTER_START;

        do {
            ScanResult<String> scanResult = jedis.scan(cursor, params);
            for (String key : scanResult.getResult()) {
                String json = jedis.get(key);
                if (json != null) {
                    results.add(gson.fromJson(json, entityClass));
                }
            }
            cursor = scanResult.getCursor();
        } while (!"0".equals(cursor));

        return results;
    }

    public CompletableFuture<List<T>> findAllAsync() {
        return CompletableFuture.supplyAsync(this::findAll, executor);
    }

    private String redisKey(Object id) {
        return connectionManager.key(metadata.keyspace() + ":" + id);
    }
}
