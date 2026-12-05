package com.tulparmc.tulparredis.pubsub;

import com.tulparmc.tulparredis.core.RedisConnectionManager;
import redis.clients.jedis.Jedis;
import redis.clients.jedis.UnifiedJedis;
import redis.clients.jedis.JedisPubSub;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.logging.Logger;

/**
 * Cross-server/cross-process messaging on top of Redis {@code PUBLISH}/{@code SUBSCRIBE}.
 *
 * <p>
 * Each subscribed channel gets its own dedicated (non-pooled) connection and
 * background thread, since {@code SUBSCRIBE} blocks the connection for as
 * long as the subscription is active. Multiple listeners can be attached to
 * the same channel; the underlying subscription is only opened once.
 */
public class TulparPubSub {

    private final RedisConnectionManager connectionManager;
    private final Logger logger;
    private final Map<String, ChannelSubscription> subscriptions = new ConcurrentHashMap<>();

    public TulparPubSub(RedisConnectionManager connectionManager, Logger logger) {
        this.connectionManager = connectionManager;
        this.logger = logger;
    }

    /** Registers a listener for a channel, opening the subscription if this is the first listener. */
    public void subscribe(String channel, RedisMessageListener listener) {
        subscriptions.compute(channel, (ch, existing) -> {
            if (existing != null) {
                existing.listeners.add(listener);
                return existing;
            }
            ChannelSubscription subscription = new ChannelSubscription(channel);
            subscription.listeners.add(listener);
            subscription.start();
            return subscription;
        });
    }

    /** Closes the subscription for a channel and drops all its listeners. */
    public void unsubscribe(String channel) {
        ChannelSubscription subscription = subscriptions.remove(channel);
        if (subscription != null) {
            subscription.stop();
        }
    }

    public void publish(String channel, String message) {
        UnifiedJedis jedis = connectionManager.client();
        jedis.publish(connectionManager.key(channel), message);
    }

    /** Closes every open subscription. Called from {@code TulparRedis#shutdown()}. */
    public void shutdown() {
        subscriptions.values().forEach(ChannelSubscription::stop);
        subscriptions.clear();
    }

    private final class ChannelSubscription {

        private final String channel;
        private final List<RedisMessageListener> listeners = new CopyOnWriteArrayList<>();
        private Jedis jedis;
        private JedisPubSub jedisPubSub;
        private Thread thread;

        private ChannelSubscription(String channel) {
            this.channel = channel;
        }

        private void start() {
            jedis = connectionManager.createDedicatedConnection();
            jedisPubSub = new JedisPubSub() {
                @Override
                public void onMessage(String ch, String message) {
                    for (RedisMessageListener listener : listeners) {
                        try {
                            listener.onMessage(channel, message);
                        } catch (Exception e) {
                            logger.warning("[TulparRedis] Listener for channel '" + channel
                                    + "' threw an exception: " + e.getMessage());
                        }
                    }
                }
            };

            thread = new Thread(() -> {
                try {
                    jedis.subscribe(jedisPubSub, connectionManager.key(channel));
                } catch (Exception e) {
                    if (!Thread.currentThread().isInterrupted()) {
                        logger.warning("[TulparRedis] Pub/Sub subscription to '" + channel
                                + "' terminated unexpectedly: " + e.getMessage());
                    }
                }
            }, "TulparRedis-PubSub-" + channel);
            thread.setDaemon(true);
            thread.start();
        }

        private void stop() {
            try {
                if (jedisPubSub != null && jedisPubSub.isSubscribed()) {
                    jedisPubSub.unsubscribe();
                }
            } finally {
                if (jedis != null) {
                    jedis.close();
                }
            }
        }
    }
}
