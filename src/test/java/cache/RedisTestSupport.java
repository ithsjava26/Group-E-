package cache;

import redis.clients.jedis.JedisPooled;
import redis.clients.jedis.params.ScanParams;
import redis.clients.jedis.resps.ScanResult;

import java.util.UUID;

/** Helpers for tests that need a real Redis (docker compose up -d). */
public final class RedisTestSupport {

    private RedisTestSupport() {
    }

    public static JedisPooled connect() {
        return new JedisPooled("localhost", 6379);
    }

    public static boolean isRunning(JedisPooled redis) {
        try {
            return "PONG".equals(redis.ping());
        } catch (RuntimeException e) {
            return false;
        }
    }

    /** A unique key prefix per test, so tests never touch the app's real keys or each other. */
    public static String uniquePrefix() {
        return "test:" + UUID.randomUUID() + ":";
    }

    /** Deletes every key that starts with the given test prefix (SCAN, safe for a shared Redis). */
    public static void deleteKeys(JedisPooled redis, String prefix) {
        ScanParams params = new ScanParams().match(prefix + "*").count(100);
        String cursor = ScanParams.SCAN_POINTER_START;
        do {
            ScanResult<String> page = redis.scan(cursor, params);
            for (String key : page.getResult()) {
                redis.del(key);
            }
            cursor = page.getCursor();
        } while (!cursor.equals(ScanParams.SCAN_POINTER_START));
    }
}