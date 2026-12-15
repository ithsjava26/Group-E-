package cache;

import redis.clients.jedis.JedisPooled;

import java.util.List;
import java.util.Optional;

/**
 * The most recent searches, stored in the Redis list "recent:queries" with LPUSH + LTRIM.
 * Entries are whole commands - "vsearch how do we handle errors", so they can be run again with !n.
 */
public class QueryHistory {

    private static final String KEY_NAME = "recent:queries";

    private final JedisPooled redis;
    private final String key;
    private final int maxSize;

    /**
     * @param keyPrefix "" in the app; tests pass a unique prefix so they never touch real data
     * @param maxSize   how many entries to keep (the assignment suggests 10-20)
     */
    public QueryHistory(JedisPooled redis, String keyPrefix, int maxSize) {
        if (maxSize < 1) {
            throw new IllegalArgumentException("maxSize must be at least 1");
        }
        this.redis = redis;
        this.key = keyPrefix + KEY_NAME;
        this.maxSize = maxSize;
    }

    /** Puts the entry first. A repeated search moves to the top instead of appearing twice. */
    public void add(String entry) {
        if (entry == null || entry.isBlank()) {
            return;
        }
        String clean = entry.strip();
        redis.lrem(key, 0, clean);            // remove an older copy of the same search
        redis.lpush(key, clean);              // newest first
        redis.ltrim(key, 0, maxSize - 1);     // keep only the latest maxSize entries
    }

    /** Newest first. */
    public List<String> recent() {
        return redis.lrange(key, 0, -1);
    }

    /** Entry number n as shown by the "history" command (1 = newest). Empty if there is no such entry. */
    public Optional<String> get(int number) {
        if (number < 1 || number > maxSize) {
            return Optional.empty();
        }
        List<String> entries = redis.lrange(key, number - 1, number - 1);
        return entries.isEmpty() ? Optional.empty() : Optional.of(entries.getFirst());
    }

    public void clear() {
        redis.del(key);
    }
}