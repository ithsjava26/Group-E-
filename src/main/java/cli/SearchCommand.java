package cli;

import model.SearchMode;
import search.SearchService;

/**
 * "search <words>" (full text) and "vsearch <question>" (vector). One class, two commands.
 */
public class SearchCommand implements Command {

    private final SearchService searchService;
    private final SearchMode mode;

    public SearchCommand(SearchService searchService, SearchMode mode) {
        this.searchService = searchService;
        this.mode = mode;
    }

    @Override
    public String name() {
        return mode == SearchMode.FULLTEXT ? "search" : "vsearch";
    }

    @Override
    public String description() {
        return mode == SearchMode.FULLTEXT
                ? "Full-text search for words, or a \"phrase\" in quotes"
                : "Semantic (vector) search, e.g. vsearch how do I cook pasta?";
    }

    @Override
    public String run(String input) {
        return SearchResultPrinter.print(mode == SearchMode.FULLTEXT
                ? searchService.fullText(input)
                : searchService.vector(input));
    }
}