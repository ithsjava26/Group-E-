package cache;

import redis.clients.jedis.JedisPooled;

import java.util.EnumMap;
import java.util.Map;

/**
 * Usage statistics kept in Redis with INCR,example: number of searches and cache hits vs misses.
 * Counters live in Redis, so they survive restarts of the CLI until reset() is called.
 */
public class StatsCounter {

    private final JedisPooled redis;
    private final String keyPrefix;

    /**
     * @param keyPrefix "" in the app; tests pass a unique prefix so they never touch real data
     */
    public StatsCounter(JedisPooled redis, String keyPrefix) {
        this.redis = redis;
        this.keyPrefix = keyPrefix;
    }

    /** Adds 1 and returns the new value. */
    public long increment(Counter counter) {
        return redis.incr(key(counter));
    }

    /** Adds amount (number of chunks in one import) and returns the new value. */
    public long incrementBy(Counter counter, long amount) {
        return redis.incrBy(key(counter), amount);
    }

    /** Current value, 0 if the counter was never increased. */
    public long get(Counter counter) {
        String value = redis.get(key(counter));
        return value == null ? 0 : Long.parseLong(value);
    }

    /** Every counter with its value, in enum order. Used by the "stats" command. */
    public Map<Counter, Long> all() {
        Map<Counter, Long> values = new EnumMap<>(Counter.class);
        for (Counter counter : Counter.values()) {
            values.put(counter, get(counter));
        }
        return values;
    }

    /** Sets every counter back to 0 - before the demo. */
    public void reset() {
        for (Counter counter : Counter.values()) {
            redis.del(key(counter));
        }
    }

    private String key(Counter counter) {
        return keyPrefix + "stats:" + counter.keyName();
    }
}