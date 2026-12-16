package cache;

import redis.clients.jedis.JedisPooled;

import java.util.UUID;

/** Helpers for tests that need a real Redis (docker compose up -d). */
final class RedisTestSupport {

    private RedisTestSupport() {
    }

    static JedisPooled connect() {
        return new JedisPooled("localhost", 6379);
    }

    static boolean isRunning(JedisPooled redis) {
        try {
            return "PONG".equals(redis.ping());
        } catch (RuntimeException e) {
            return false;
        }
    }

    /** A unique key prefix per test, so tests never touch the app's real keys or each other. */
    static String uniquePrefix() {
        return "test:" + UUID.randomUUID() + ":";
    }
}