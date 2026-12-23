package search;

import model.SearchResult;

/**
 * What the CLI needs to show after a search: the result plus where it came from.
 *
 * @param result          the hits (result.fromCache() tells if they came from Redis)
 * @param millis          how long the search took
 * @param ttlSeconds      seconds until the cached result expires in Redis (0 if the result was not cached)
 * @param embeddingCached vector search only: true if the query embedding came from the Redis cache
 */
public record SearchOutcome(SearchResult result, long millis, long ttlSeconds, boolean embeddingCached) {
}