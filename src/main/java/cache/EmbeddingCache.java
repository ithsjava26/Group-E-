package cache;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import exception.CacheException;
import redis.clients.jedis.JedisPooled;
import redis.clients.jedis.exceptions.JedisException;

import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * Caches query embeddings in Redis with a TTL, so asking the same question again
 * does not call Ollama a second time.
 *
 * Key example: "cache:embedding:nomic-embed-text:how do we name variables"
 * The model name is part of the key, so switching models never returns wrong vectors.
 */
public class EmbeddingCache {

    private static final TypeReference<List<Double>> VECTOR_TYPE = new TypeReference<>() {
    };

    private final JedisPooled redis;
    private final String keyPrefix;
    private final String model;
    private final int ttlSeconds;
    private final ObjectMapper mapper = new ObjectMapper();

    /**
     * @param keyPrefix  "" in the app; tests pass a unique prefix so they never touch real data
     * @param model      embedding model name - "nomic-embed-text"
     * @param ttlSeconds how long a vector stays in the cache
     */
    public EmbeddingCache(JedisPooled redis, String keyPrefix, String model, int ttlSeconds) {
        if (ttlSeconds < 1) {
            throw new IllegalArgumentException("ttlSeconds must be at least 1");
        }
        this.redis = redis;
        this.keyPrefix = keyPrefix;
        this.model = model;
        this.ttlSeconds = ttlSeconds;
    }

    public Optional<List<Double>> get(String text) {
        String json = redisCall(() -> redis.get(key(text)));
        if (json == null) {
            return Optional.empty();
        }
        try {
            return Optional.of(mapper.readValue(json, VECTOR_TYPE));
        } catch (JsonProcessingException e) {
            throw new CacheException("Cached embedding could not be read", e);
        }
    }

    public void put(String text, List<Double> vector) {
        String json;
        try {
            json = mapper.writeValueAsString(vector);
        } catch (JsonProcessingException e) {
            throw new CacheException("Could not convert embedding to JSON", e);
        }
        redisCall(() -> redis.setex(key(text), ttlSeconds, json));
    }

    private String key(String text) {
        return keyPrefix + "cache:embedding:" + model + ":" + QueryNormalizer.normalize(text);
    }

    private <T> T redisCall(Supplier<T> action) {
        try {
            return action.get();
        } catch (JedisException e) {
            throw new CacheException("Redis is not available: " + e.getMessage(), e);
        }
    }
}