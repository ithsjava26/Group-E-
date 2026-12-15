package model;

import java.util.List;

/**
 * The answer to one search: the query, how it was searched and the hits found.
 *
 * @param query     the text that was searched for
 * @param mode      the type of search (full-text or vector)
 * @param hits      the matching hits, best hit first
 * @param fromCache true if the answer was fetched from the Redis cache, false if it came from MongoDB
 */

public record SearchResult(String query, SearchMode mode, List<SearchHit> hits, boolean fromCache) {
}
