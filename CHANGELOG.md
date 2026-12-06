# Changelog

## 1.1.0

- Built with Gradle and Java 25 (was Maven, Java 21); the jar is still bundled and relocated.
- gson is bundled and relocated too (`com.tulparmc.tulparredis.libs.gson`), and so is everything jedis 8 brings along
  (`redis.clients.authentication`, errorprone annotations): the jar holds no class outside `com.tulparmc.tulparredis`.
- Source is now the module TulparCoreMain compiles against (git submodule), so the served jar and the compiled one
  are the same.

## 1.0.0

- First release.
