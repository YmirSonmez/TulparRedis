# TulparRedis

Standalone Redis framework (connection pooling, pub/sub, cache, distributed lock, a lightweight repository layer)
shared across TulparMC projects. Pure Java, no Bukkit/Paper dependency, so the same jar drops into a Paper plugin, a
Velocity proxy, or any plain JVM application.

The jar is self-contained: jedis, commons-pool2, slf4j and gson are bundled and relocated under
`com.tulparmc.tulparredis.libs`, so they never collide with another plugin's copy.

## Dependency

Served by [JitPack](https://jitpack.io) from the git tags of this repository:

```groovy
repositories { maven { url = 'https://jitpack.io' } }
dependencies { implementation 'com.github.YmirSonmez:TulparRedis:v1.1.0' }
```

## Usage

```java
TulparRedis redis = TulparRedis.builder()
        .host("localhost")
        .password("secret")
        .keyPrefix("network:")
        .build();

redis.strings().set("greeting", "hello");
redis.cache().put("player:" + uuid, profile, 300);
redis.pubSub().subscribe("chat.global", (channel, message) -> broadcast(message));
redis.pubSub().publish("chat.global", "hello everyone");

redis.shutdown();
```

Also: `hashes()`, `lists()`, `sets()`, `sortedSets()`, `keys()`, `cache(namespace)`, `newLock(key)` (distributed
lock) and `repository(EntityClass.class)` for `@RedisEntity` / `@RedisId` records.

## Building

Java 25, Gradle wrapper included:

```bash
./gradlew build                 # tests + build/libs/tulparredis.jar (bundled) and tulparredis-plain.jar
./gradlew publishToMavenLocal   # com.tulparmc:tulparredis:<version>
```

## Releasing

1. Bump `version` in `gradle.properties` (SemVer).
2. Commit, tag `v<version>`, push the tag; JitPack builds it on first request.
3. In TulparCoreMain, move the `externals/TulparRedis` submodule to the tag and set
   `CoreDependencies.TULPARREDIS` to the same tag (its `TulparRedisVersionTest` checks the two).

## License

MIT, see [LICENSE](LICENSE).
