package com.tulparmc.tulparredis.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Excludes a field from the JSON stored by
 * {@link com.tulparmc.tulparredis.repository.RedisRepository} — for
 * transient/derived state that shouldn't round-trip through Redis.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.FIELD)
public @interface RedisIgnore {
}
