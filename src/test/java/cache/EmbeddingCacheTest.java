package cache;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import redis.clients.jedis.JedisPooled;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class EmbeddingCacheTest {

    private JedisPooled redis;
    private String prefix;
    private EmbeddingCache cache;

    @BeforeEach
    void setUp() {
        redis = RedisTestSupport.connect();
        assumeTrue(RedisTestSupport.isRunning(redis), "Redis not running, skipping");
        prefix = RedisTestSupport.uniquePrefix();
        cache = new EmbeddingCache(redis, prefix, "nomic-embed-text", 60);
    }

    @AfterEach
    void tearDown() {
        if (prefix != null) {
            RedisTestSupport.deleteKeys(redis, prefix);
        }
        redis.close();
    }

    @Test
    void emptyCacheIsMiss() {
        assertTrue(cache.get("how do we name variables").isEmpty());
    }

    @Test
    void storedVectorComesBackUnchanged() {
        List<Double> vector = List.of(0.12, -0.5, 0.987654321);

        cache.put("how do we name variables", vector);

        assertEquals(vector, cache.get("how do we name variables").orElseThrow());
    }

    @Test
    void caseAndSpacesDoNotMatter() {
        cache.put("how do we name variables", List.of(1.0, 2.0));

        assertTrue(cache.get("  How do we NAME variables ").isPresent());
    }

    @Test
    void differentModelIsMiss() {
        cache.put("how do we name variables", List.of(1.0, 2.0));
        EmbeddingCache otherModel = new EmbeddingCache(redis, prefix, "bge-m3", 60);

        assertTrue(otherModel.get("how do we name variables").isEmpty());
    }
}