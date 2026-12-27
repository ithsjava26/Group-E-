package search;

import cache.Counter;
import cache.EmbeddingCache;
import cache.QueryHistory;
import cache.RedisTestSupport;
import cache.SearchCache;
import cache.StatsCounter;
import exception.DocSearchException;
import model.SearchHit;
import model.SearchMode;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import redis.clients.jedis.JedisPooled;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Uses a real Redis, hit docker compose up -d and fake MongoDB/Ollama,
 * so we can count how often the "expensive" parts are called.
 */
class SearchServiceTest {

    private final AtomicInteger fullTextCalls = new AtomicInteger();
    private final AtomicInteger embedCalls = new AtomicInteger();
    private final AtomicInteger vectorCalls = new AtomicInteger();
    private List<SearchHit> vectorHits;

    private JedisPooled redis;
    private String prefix;
    private SearchCache searchCache;
    private StatsCounter stats;
    private QueryHistory history;
    private SearchService service;

    @BeforeEach
    void setUp() {
        redis = RedisTestSupport.connect();
        assumeTrue(RedisTestSupport.isRunning(redis), "Redis not running, skipping");
        prefix = RedisTestSupport.uniquePrefix();

        searchCache = new SearchCache(redis, prefix, 60);
        stats = new StatsCounter(redis, prefix);
        history = new QueryHistory(redis, prefix, 20);

        vectorHits = List.of(
                new SearchHit("cooking-pasta.md", "Boil the pasta in salted water.", 0.95, 0, "doc-pasta"),
                new SearchHit("cats.md", "Cats sleep most of the day.", 0.55, 0, "doc-cats"));

        service = new SearchService(
                (query, topN) -> {
                    fullTextCalls.incrementAndGet();
                    return List.of(new SearchHit("cats.md", "Cats sleep...", 1.5, -1, "doc-cats"));
                },
                text -> {
                    embedCalls.incrementAndGet();
                    return List.of(0.9, 0.1);
                },
                (queryVector, topN) -> {
                    vectorCalls.incrementAndGet();
                    return vectorHits;
                },
                searchCache,
                new EmbeddingCache(redis, prefix, "nomic-embed-text", 60),
                stats,
                history);
    }

    @AfterEach
    void tearDown() {
        if (prefix != null) {
            RedisTestSupport.deleteKeys(redis, prefix);
        }
        redis.close();
    }

    @Test
    void firstSearchIsMissSecondIsHit() {
        SearchOutcome first = service.fullText("cats");
        SearchOutcome second = service.fullText("cats");

        assertFalse(first.result().fromCache());
        assertTrue(second.result().fromCache());
        assertEquals(1, fullTextCalls.get(), "MongoDB should be asked only once");
    }

    @Test
    void hitShowsRemainingTtl() {
        service.fullText("cats");

        SearchOutcome second = service.fullText("cats");

        assertTrue(second.ttlSeconds() > 0 && second.ttlSeconds() <= 60);
    }

    @Test
    void vectorSearchReturnsTheHitsFromMongoDb() {
        SearchOutcome outcome = service.vector("how do I cook pasta?");

        assertEquals(SearchMode.VECTOR, outcome.result().mode());
        assertEquals("cooking-pasta.md", outcome.result().hits().getFirst().fileName());
    }

    @Test
    void queryEmbeddingIsCached() {
        service.vector("how do I cook pasta?");
        searchCache.invalidateAll();                    // result cache cleared, embedding cache kept

        SearchOutcome second = service.vector("how do I cook pasta?");

        assertFalse(second.result().fromCache());
        assertTrue(second.embeddingCached());
        assertEquals(1, embedCalls.get(), "Ollama should be asked only once");
    }

    @Test
    void emptyResultIsNotCached() {
        vectorHits = List.of();

        SearchOutcome first = service.vector("pasta");
        SearchOutcome second = service.vector("pasta");

        assertEquals(0, first.ttlSeconds());
        assertFalse(second.result().fromCache());
        assertEquals(2, vectorCalls.get(), "MongoDB should be asked again");
    }

    @Test
    void countersTrackSearchesHitsAndMisses() {
        service.fullText("cats");
        service.fullText("cats");
        service.vector("pasta");

        assertEquals(3, stats.get(Counter.SEARCHES));
        assertEquals(1, stats.get(Counter.CACHE_HITS));
        assertEquals(2, stats.get(Counter.CACHE_MISSES));
    }

    @Test
    void historyStoresTheWholeCommand() {
        service.fullText("cats");
        service.vector("how do I cook pasta?");

        assertEquals(List.of("vsearch how do I cook pasta?", "search cats"), history.recent());
    }

    @Test
    void rerunRunsTheHistoryEntryAgain() {
        service.fullText("cats");
        service.vector("pasta");

        SearchOutcome outcome = service.rerun(2);           // 2 = "search cats"

        assertEquals(SearchMode.FULLTEXT, outcome.result().mode());
        assertEquals("cats", outcome.result().query());
        assertTrue(outcome.result().fromCache());
    }

    @Test
    void rerunUnknownNumberGivesClearError() {
        DocSearchException e = assertThrows(DocSearchException.class, () -> service.rerun(7));

        assertTrue(e.getMessage().contains("history"));
    }

    @Test
    void lastHitGivesTheHitsOfTheLatestSearch() {
        service.fullText("cats");
        service.vector("pasta");

        assertEquals("doc-pasta", service.lastHit(1).documentId());
        assertEquals("doc-cats", service.lastHit(2).documentId());
    }

    @Test
    void lastHitWorksWhenTheResultComesFromTheCache() {
        service.vector("pasta");
        service.fullText("cats");

        SearchOutcome outcome = service.vector("pasta");

        assertTrue(outcome.result().fromCache());
        assertEquals("doc-pasta", service.lastHit(1).documentId());
    }

    @Test
    void lastHitWithoutResultOrWithWrongNumberGivesClearError() {
        assertThrows(DocSearchException.class, () -> service.lastHit(1));

        service.vector("pasta");

        assertThrows(DocSearchException.class, () -> service.lastHit(0));
        assertThrows(DocSearchException.class, () -> service.lastHit(3));
    }

    @Test
    void blankQueryGivesClearError() {
        assertThrows(DocSearchException.class, () -> service.fullText("   "));
        assertThrows(DocSearchException.class, () -> service.vector(""));
    }
}