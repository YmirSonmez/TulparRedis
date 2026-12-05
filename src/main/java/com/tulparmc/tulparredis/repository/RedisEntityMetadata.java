package com.tulparmc.tulparredis.repository;

import com.tulparmc.tulparredis.annotation.RedisEntity;
import com.tulparmc.tulparredis.annotation.RedisId;

import java.lang.reflect.Field;

/**
 * Reflects a {@code @RedisEntity}-annotated class once at repository
 * construction time — keyspace, TTL, and the {@code @RedisId} field.
 */
final class RedisEntityMetadata<T> {

    private final String keyspace;
    private final long ttlSeconds;
    private final Field idField;

    private RedisEntityMetadata(String keyspace, long ttlSeconds, Field idField) {
        this.keyspace = keyspace;
        this.ttlSeconds = ttlSeconds;
        this.idField = idField;
    }

    static <T> RedisEntityMetadata<T> of(Class<T> entityClass) {
        RedisEntity annotation = entityClass.getAnnotation(RedisEntity.class);
        if (annotation == null) {
            throw new IllegalArgumentException(
                    entityClass.getName() + " is not annotated with @RedisEntity");
        }

        Field idField = null;
        for (Field field : entityClass.getDeclaredFields()) {
            if (field.isAnnotationPresent(RedisId.class)) {
                if (idField != null) {
                    throw new IllegalStateException(
                            entityClass.getName() + " declares more than one @RedisId field");
                }
                field.setAccessible(true);
                idField = field;
            }
        }

        if (idField == null) {
            throw new IllegalStateException(
                    entityClass.getName() + " has no field annotated with @RedisId");
        }

        return new RedisEntityMetadata<>(annotation.value(), annotation.ttlSeconds(), idField);
    }

    String keyspace() {
        return keyspace;
    }

    long ttlSeconds() {
        return ttlSeconds;
    }

    boolean hasExpiry() {
        return ttlSeconds > 0;
    }

    Object idOf(Object entity) {
        try {
            Object id = idField.get(entity);
            if (id == null) {
                throw new IllegalStateException("@RedisId field '" + idField.getName()
                        + "' is null on " + entity.getClass().getName());
            }
            return id;
        } catch (IllegalAccessException e) {
            throw new IllegalStateException("Failed to read @RedisId field '" + idField.getName() + "'", e);
        }
    }
}
