package cli;

import exception.DocSearchException;
import search.SearchService;

/**
 * "rerun <n>" runs search number n from the "history" list again (1 = newest).
 */
public class RerunCommand implements Command {

    private final SearchService searchService;

    public RerunCommand(SearchService searchService) {
        this.searchService = searchService;
    }

    @Override
    public String name() {
        return "rerun";
    }

    @Override
    public String description() {
        return "Run a search from history again, e.g. rerun 2";
    }

    @Override
    public String run(String input) {
        int number;
        try {
            number = Integer.parseInt(input.strip());
        } catch (NumberFormatException e) {
            throw new DocSearchException("Type a number from the history list, e.g. 'rerun 2'");
        }
        return SearchResultPrinter.print(searchService.rerun(number));
    }
}