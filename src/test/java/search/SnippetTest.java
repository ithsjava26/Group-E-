package search;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SnippetTest {

    @Test
    void snippetContainsTheMatchedWord() {
        String content = "Intro. ".repeat(40) + "Always salt the pasta water generously. " + "More text. ".repeat(40);

        String snippet = FullTextSearchService.snippet(content, "pasta");

        assertTrue(snippet.contains("pasta water"), snippet);
        assertTrue(snippet.startsWith("..."));
        assertTrue(snippet.endsWith("..."));
    }

    @Test
    void matchIgnoresCase() {
        String snippet = FullTextSearchService.snippet("Dogs are loyal animals.", "LOYAL");

        assertTrue(snippet.contains("loyal"));
    }

    @Test
    void phraseQuotesAreIgnoredWhenLookingForTheWord() {
        String snippet = FullTextSearchService.snippet("Cats sleep a lot every day.", "\"sleep a lot\"");

        assertTrue(snippet.contains("sleep a lot"));
    }

    @Test
    void shortTextIsReturnedWhole() {
        assertEquals("Short text.", FullTextSearchService.snippet("Short   text.", "short"));
    }

    @Test
    void noMatchGivesTheBeginning() {
        String snippet = FullTextSearchService.snippet("Java is a language. " + "x ".repeat(200), "python");

        assertTrue(snippet.startsWith("Java is a language."));
    }

    @Test
    void emptyContentGivesEmptySnippet() {
        assertEquals("", FullTextSearchService.snippet("", "pasta"));
        assertEquals("", FullTextSearchService.snippet(null, "pasta"));
    }
}