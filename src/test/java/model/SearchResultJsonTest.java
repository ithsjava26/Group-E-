package model;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SearchResultJsonTest {

    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void searchResultSurvivesJsonRoundTrip() throws Exception {
        SearchResult original = sampleResult(false);

        String json = mapper.writeValueAsString(original);
        SearchResult restored = mapper.readValue(json, SearchResult.class);

        assertEquals(original, restored);
    }

    @Test
    void fromCacheFlagSurvivesJsonRoundTrip() throws Exception {
        SearchResult original = sampleResult(true);

        String json = mapper.writeValueAsString(original);
        SearchResult restored = mapper.readValue(json, SearchResult.class);

        assertTrue(restored.fromCache());
        assertEquals(original, restored);
    }

    @Test
    void emptyHitListSurvivesJsonRoundTrip() throws Exception {
        SearchResult original = new SearchResult("nothing", SearchMode.FULLTEXT, List.of(), false);

        String json = mapper.writeValueAsString(original);
        SearchResult restored = mapper.readValue(json, SearchResult.class);

        assertEquals(original, restored);
        assertTrue(restored.hits().isEmpty());
    }

    private static SearchResult sampleResult(boolean fromCache) {
        List<SearchHit> hits = List.of(
                new SearchHit("coding-style.md", "Use camelCase for methods", 0.91, 2, "doc-1"),
                new SearchHit("errors.txt", "Throw DocSearchException", 0.74, -1, "doc-2"));
        return new SearchResult("naming rules", SearchMode.VECTOR, hits, fromCache);
    }
}