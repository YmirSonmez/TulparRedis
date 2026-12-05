package com.tulparmc.tulparredis.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks the field a {@link com.tulparmc.tulparredis.repository.RedisRepository}
 * uses to build the entity's Redis key. Exactly one field per
 * {@link RedisEntity} class must carry this annotation.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.FIELD)
public @interface RedisId {
}
