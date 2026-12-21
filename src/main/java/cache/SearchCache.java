package cache;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import exception.CacheException;
import model.SearchMode;
import model.SearchResult;
import redis.clients.jedis.JedisPooled;
import redis.clients.jedis.exceptions.JedisException;

import java.util.Locale;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * Caches whole search results in Redis as JSON, with a TTL (SETEX).
 *
 * Key example: "cache:search:v3:vector:5:how do we name variables"
 * The version number - v3 comes from the counter "cache:version". After an import,
 * invalidateAll() increases it with INCR, so old results are never used again
 * and simply expire by their TTL.
 */
public class SearchCache {

    private static final String VERSION_KEY = "cache:version";

    private final JedisPooled redis;
    private final String keyPrefix;
    private final int ttlSeconds;
    private final ObjectMapper mapper = new ObjectMapper();

    /**
     * @param keyPrefix  "" in the app; tests pass a unique prefix so they never touch real data
     * @param ttlSeconds how long a result stays in the cache
     */
    public SearchCache(JedisPooled redis, String keyPrefix, int ttlSeconds) {
        if (ttlSeconds < 1) {
            throw new IllegalArgumentException("ttlSeconds must be at least 1");
        }
        this.redis = redis;
        this.keyPrefix = keyPrefix;
        this.ttlSeconds = ttlSeconds;
    }

    /** The cached result marked with fromCache = true, or empty on a cache miss. */
    public Optional<SearchResult> get(SearchMode mode, String query, int topN) {
        String json = redisCall(() -> redis.get(key(mode, query, topN)));
        if (json == null) {
            return Optional.empty();
        }
        SearchResult cached = fromJson(json);
        return Optional.of(new SearchResult(cached.query(), cached.mode(), cached.hits(), true));
    }

    /** Stores the result for ttlSeconds. */
    public void put(SearchResult result, int topN) {
        SearchResult toStore = new SearchResult(result.query(), result.mode(), result.hits(), false);
        String json = toJson(toStore);
        String key = key(result.mode(), result.query(), topN);
        redisCall(() -> redis.setex(key, ttlSeconds, json));
    }

    /** Seconds until the cached entry expires, 0 if there is no entry. Nice to show in the demo. */
    public long secondsToLive(SearchMode mode, String query, int topN) {
        long ttl = redisCall(() -> redis.ttl(key(mode, query, topN)));
        return Math.max(ttl, 0);
    }

    /** Call after every import that changed data, so no outdated results are shown. */
    public void invalidateAll() {
        redisCall(() -> redis.incr(keyPrefix + VERSION_KEY));
    }

    public int ttlSeconds() {
        return ttlSeconds;
    }

    private String key(SearchMode mode, String query, int topN) {
        String version = redisCall(() -> redis.get(keyPrefix + VERSION_KEY));
        return keyPrefix + "cache:search:v" + (version == null ? "0" : version)
                + ":" + mode.name().toLowerCase(Locale.ROOT)
                + ":" + topN
                + ":" + QueryNormalizer.normalize(query);
    }

    private String toJson(SearchResult result) {
        try {
            return mapper.writeValueAsString(result);
        } catch (JsonProcessingException e) {
            throw new CacheException("Could not convert search result to JSON", e);
        }
    }

    private SearchResult fromJson(String json) {
        try {
            return mapper.readValue(json, SearchResult.class);
        } catch (JsonProcessingException e) {
            throw new CacheException("Cached search result could not be read", e);
        }
    }

    private <T> T redisCall(Supplier<T> action) {
        try {
            return action.get();
        } catch (JedisException e) {
            throw new CacheException("Redis is not available: " + e.getMessage(), e);
        }
    }
}