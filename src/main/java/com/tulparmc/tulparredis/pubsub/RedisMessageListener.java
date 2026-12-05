package com.tulparmc.tulparredis.pubsub;

/** Callback invoked for every message received on a subscribed channel. */
@FunctionalInterface
public interface RedisMessageListener {

    void onMessage(String channel, String message);
}
