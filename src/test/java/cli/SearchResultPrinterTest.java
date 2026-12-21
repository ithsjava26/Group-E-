package cli;

import model.SearchHit;
import model.SearchMode;
import model.SearchResult;
import org.junit.jupiter.api.Test;
import search.SearchOutcome;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SearchResultPrinterTest {

    private static final List<SearchHit> HITS = List.of(
            new SearchHit("cooking-pasta.md", "Boil the pasta in salted water.", 0.8123, 2, "doc-1"));

    @Test
    void cacheHitShowsRedisAndTtl() {
        String text = SearchResultPrinter.print(new SearchOutcome(
                new SearchResult("pasta", SearchMode.VECTOR, HITS, true), 3, 247, true));

        assertTrue(text.contains("Source: Redis cache, HIT"));
        assertTrue(text.contains("expires in 247 s"));
    }

    @Test
    void cacheMissShowsMongoDb() {
        String text = SearchResultPrinter.print(new SearchOutcome(
                new SearchResult("pasta", SearchMode.VECTOR, HITS, false), 120, 300, false));

        assertTrue(text.contains("Source: MongoDB, cache MISS"));
        assertTrue(text.contains("saved in Redis cache for 300 s"));
        assertTrue(text.contains("computed by Ollama"));
    }

    @Test
    void hitShowsFileChunkScoreAndText() {
        String text = SearchResultPrinter.print(new SearchOutcome(
                new SearchResult("pasta", SearchMode.VECTOR, HITS, false), 5, 300, false));

        assertTrue(text.contains("1. cooking-pasta.md"));
        assertTrue(text.contains("(chunk 2)"));
        assertTrue(text.contains("similarity 0.812"));
        assertTrue(text.contains("Boil the pasta"));
    }

    @Test
    void fullTextShowsScoreWithoutChunk() {
        List<SearchHit> hits = List.of(new SearchHit("cats.md", "Cats sleep...", 1.5, -1, "doc-2"));

        String text = SearchResultPrinter.print(new SearchOutcome(
                new SearchResult("cats", SearchMode.FULLTEXT, hits, false), 4, 300, false));

        assertTrue(text.contains("score 1.500"));
        assertFalse(text.contains("chunk"));
        assertFalse(text.contains("Query embedding"));
    }

    @Test
    void noHitsSaysSo() {
        String text = SearchResultPrinter.print(new SearchOutcome(
                new SearchResult("xyz", SearchMode.FULLTEXT, List.of(), false), 2, 300, false));

        assertTrue(text.contains("No results."));
    }

    @Test
    void redisDownSaysNotCached() {
        String text = SearchResultPrinter.print(new SearchOutcome(
                new SearchResult("pasta", SearchMode.FULLTEXT, HITS, false), 9, 0, false));

        assertTrue(text.contains("Redis not available"));
    }
}