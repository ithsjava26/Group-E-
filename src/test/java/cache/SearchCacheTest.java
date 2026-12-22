package cache;

import model.SearchHit;
import model.SearchMode;
import model.SearchResult;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import redis.clients.jedis.JedisPooled;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class SearchCacheTest {

    private static final int TTL = 60;

    private JedisPooled redis;
    private String prefix;
    private SearchCache cache;

    @BeforeEach
    void setUp() {
        redis = RedisTestSupport.connect();
        assumeTrue(RedisTestSupport.isRunning(redis), "Redis not running, skipping");
        prefix = RedisTestSupport.uniquePrefix();
        cache = new SearchCache(redis, prefix, TTL);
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
        assertEquals(Optional.empty(), cache.get(SearchMode.VECTOR, "naming rules", 5));
    }

    @Test
    void storedResultComesBackMarkedFromCache() {
        SearchResult fromMongo = sampleResult("naming rules", SearchMode.VECTOR);

        cache.put(fromMongo, 5);
        SearchResult cached = cache.get(SearchMode.VECTOR, "naming rules", 5).orElseThrow();

        assertTrue(cached.fromCache());
        assertEquals(fromMongo.hits(), cached.hits());
        assertEquals("naming rules", cached.query());
    }

    @Test
    void differentModeOrTopNIsMiss() {
        cache.put(sampleResult("naming rules", SearchMode.VECTOR), 5);

        assertTrue(cache.get(SearchMode.FULLTEXT, "naming rules", 5).isEmpty());
        assertTrue(cache.get(SearchMode.VECTOR, "naming rules", 3).isEmpty());
    }

    @Test
    void caseAndSpacesDoNotMatter() {
        cache.put(sampleResult("naming rules", SearchMode.FULLTEXT), 5);

        assertTrue(cache.get(SearchMode.FULLTEXT, "  Naming   RULES ", 5).isPresent());
    }

    @Test
    void storedEntryHasTtl() {
        cache.put(sampleResult("naming rules", SearchMode.VECTOR), 5);

        long ttl = cache.secondsToLive(SearchMode.VECTOR, "naming rules", 5);

        assertTrue(ttl > 0 && ttl <= TTL, "ttl was " + ttl);
    }

    @Test
    void missingEntryHasNoTtl() {
        assertEquals(0, cache.secondsToLive(SearchMode.VECTOR, "nothing here", 5));
    }

    @Test
    void entryExpiresAfterTtl() throws InterruptedException {
        SearchCache shortCache = new SearchCache(redis, prefix, 1);
        shortCache.put(sampleResult("short lived", SearchMode.VECTOR), 5);

        Thread.sleep(1500);

        assertTrue(shortCache.get(SearchMode.VECTOR, "short lived", 5).isEmpty());
    }

    @Test
    void invalidateAllMakesOldResultsMiss() {
        cache.put(sampleResult("naming rules", SearchMode.VECTOR), 5);

        cache.invalidateAll();

        assertFalse(cache.get(SearchMode.VECTOR, "naming rules", 5).isPresent());
    }

    @Test
    void ttlMustBePositive() {
        assertThrows(IllegalArgumentException.class, () -> new SearchCache(redis, prefix, 0));
    }

    private static SearchResult sampleResult(String query, SearchMode mode) {
        List<SearchHit> hits = List.of(
                new SearchHit("coding-style.md", "Use camelCase for methods", 0.91, 2, "doc-1"),
                new SearchHit("errors.md", "Wrap MongoDB errors in StorageException", 0.74, 0, "doc-2"));
        return new SearchResult(query, mode, hits, false);
    }
}