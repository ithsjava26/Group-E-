package search;

import cache.Counter;
import cache.EmbeddingCache;
import cache.QueryHistory;
import cache.SearchCache;
import cache.StatsCounter;
import exception.CacheException;
import exception.DocSearchException;
import model.SearchHit;
import model.SearchMode;
import model.SearchResult;
import redis.clients.jedis.exceptions.JedisException;

import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * The one place the CLI calls for "search", "vsearch" and "rerun".
 *
 * For every search it:
 * 1. counts it (INCR) and saves it in the history (LPUSH + LTRIM)
 * 2. looks in the Redis cache: HIT returns at once, MISS searches in MongoDB and caches the result with a TTL
 * 3. for vector search, also caches the query embedding, so Ollama is not asked twice for the same question
 *
 * Redis only makes things faster. If Redis is down, searching still works straight from MongoDB.
 */
public class SearchService {

    public static final int TOP_N = 5;

    private static final String FULLTEXT_COMMAND = "search";
    private static final String VECTOR_COMMAND = "vsearch";

    private final TextSearch fullTextSearch;
    private final Function<String, List<Double>> embedder;
    private final VectorSearch vectorSearch;
    private final SearchCache searchCache;
    private final EmbeddingCache embeddingCache;
    private final StatsCounter stats;
    private final QueryHistory history;

    /** The hits of the latest search, so "export" can use the numbers shown on the screen. */
    private List<SearchHit> lastHits = List.of();

    /** Full text search: query and topN in, best hits out. FullTextSearchService::search fits here. */
    public interface TextSearch {
        List<SearchHit> search(String query, int topN);
    }

    /** Vector search: embedding of the question and topN in, best hits out. VectorSearchService::search fits here. */
    public interface VectorSearch {
        List<SearchHit> search(List<Double> queryVector, int topN);
    }

    /**
     * @param fullTextSearch usually fullTextSearchService::search
     * @param embedder       usually ollamaEmbeddingClient::embed
     * @param vectorSearch   usually vectorSearchService::search
     */
    public SearchService(TextSearch fullTextSearch,
                         Function<String, List<Double>> embedder,
                         VectorSearch vectorSearch,
                         SearchCache searchCache,
                         EmbeddingCache embeddingCache,
                         StatsCounter stats,
                         QueryHistory history) {
        this.fullTextSearch = fullTextSearch;
        this.embedder = embedder;
        this.vectorSearch = vectorSearch;
        this.searchCache = searchCache;
        this.embeddingCache = embeddingCache;
        this.stats = stats;
        this.history = history;
    }

    public SearchOutcome fullText(String query) {
        String clean = requireQuery(query);
        record(FULLTEXT_COMMAND, clean);
        return cachedSearch(SearchMode.FULLTEXT, clean, () -> fullTextSearch.search(clean, TOP_N), false);
    }

    public SearchOutcome vector(String query) {
        String clean = requireQuery(query);
        record(VECTOR_COMMAND, clean);

        long start = System.nanoTime();
        Optional<SearchResult> cached = cacheGet(SearchMode.VECTOR, clean);
        if (cached.isPresent()) {
            return hit(cached.get(), start, SearchMode.VECTOR, clean, true);
        }

        Optional<List<Double>> cachedVector = embeddingCacheGet(clean);
        List<Double> queryVector = cachedVector.orElseGet(() -> {
            List<Double> vector = embedder.apply(clean);
            embeddingCachePut(clean, vector);
            return vector;
        });

        List<SearchHit> hits = vectorSearch.search(queryVector, TOP_N);
        return miss(new SearchResult(clean, SearchMode.VECTOR, hits, false), start, cachedVector.isPresent());
    }

    /**
     * Runs search number n from the "history" list again (1 = newest).
     */
    public SearchOutcome rerun(int number) {
        String entry = safely(() -> history.get(number), Optional.<String>empty())
                .orElseThrow(() -> new DocSearchException(
                        "There is no search number " + number + " in the history. Type 'history' to see the list."));

        int space = entry.indexOf(' ');
        String command = space < 0 ? entry : entry.substring(0, space);
        String query = space < 0 ? "" : entry.substring(space + 1);
        return switch (command) {
            case FULLTEXT_COMMAND -> fullText(query);
            case VECTOR_COMMAND -> vector(query);
            default -> throw new DocSearchException("Cannot run history entry: " + entry);
        };
    }

    /**
     * Hit number n from the latest search (1 = best hit), as shown on the screen.
     */
    public SearchHit lastHit(int number) {
        if (lastHits.isEmpty()) {
            throw new DocSearchException("There are no search results yet. Run 'search' or 'vsearch' first.");
        }
        if (number < 1 || number > lastHits.size()) {
            throw new DocSearchException("There is no result number " + number
                    + ". The latest search has results 1 to " + lastHits.size() + ".");
        }
        return lastHits.get(number - 1);
    }

    // here the cache flow shared by both search types

    private SearchOutcome cachedSearch(SearchMode mode, String query,
                                       Supplier<List<SearchHit>> searchInMongo, boolean embeddingCached) {
        long start = System.nanoTime();
        Optional<SearchResult> cached = cacheGet(mode, query);
        if (cached.isPresent()) {
            return hit(cached.get(), start, mode, query, embeddingCached);
        }
        SearchResult fresh = new SearchResult(query, mode, searchInMongo.get(), false);
        return miss(fresh, start, embeddingCached);
    }

    private SearchOutcome hit(SearchResult cached, long start, SearchMode mode, String query, boolean embeddingCached) {
        count(Counter.CACHE_HITS);
        lastHits = cached.hits();
        long ttl = safely(() -> searchCache.secondsToLive(mode, query, TOP_N), 0L);
        return new SearchOutcome(cached, millisSince(start), ttl, embeddingCached);
    }

    private SearchOutcome miss(SearchResult fresh, long start, boolean embeddingCached) {
        count(Counter.CACHE_MISSES);
        lastHits = fresh.hits();
        // An empty result is not cached: right after an import, MongoDB may still be indexing the new chunks
        boolean stored = !fresh.hits().isEmpty() && safely(() -> {
            searchCache.put(fresh, TOP_N);
            return true;
        }, false);
        long ttl = stored ? searchCache.ttlSeconds() : 0;
        return new SearchOutcome(fresh, millisSince(start), ttl, embeddingCached);
    }

    // some small helpers

    private static String requireQuery(String query) {
        if (query == null || query.isBlank()) {
            throw new DocSearchException("Please type what to search for, e.g. 'search pasta' or 'vsearch how do I cook pasta?'");
        }
        return query.strip();
    }

    private void record(String command, String query) {
        count(Counter.SEARCHES);
        safely(() -> {
            history.add(command + " " + query);
            return null;
        }, null);
    }

    private void count(Counter counter) {
        safely(() -> stats.increment(counter), 0L);
    }

    private Optional<SearchResult> cacheGet(SearchMode mode, String query) {
        return safely(() -> searchCache.get(mode, query, TOP_N), Optional.empty());
    }

    private Optional<List<Double>> embeddingCacheGet(String query) {
        return safely(() -> embeddingCache.get(query), Optional.empty());
    }

    private void embeddingCachePut(String query, List<Double> vector) {
        safely(() -> {
            embeddingCache.put(query, vector);
            return null;
        }, null);
    }

    /** Runs a Redis action. If Redis fails, returns the fallback, so searching still works without Redis. */
    private static <T> T safely(Supplier<T> redisAction, T fallback) {
        try {
            return redisAction.get();
        } catch (CacheException | JedisException e) {
            return fallback;
        }
    }

    private static long millisSince(long startNanos) {
        return (System.nanoTime() - startNanos) / 1_000_000;
    }
}