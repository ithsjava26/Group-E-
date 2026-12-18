package cli;

import cache.QueryHistory;

import java.util.List;

/**
 * Shows the recent command lines as a numbered list, newest first.
 * The numbers match {@link QueryHistory#get(int)}, so a command that reruns an
 * entry can use them directly.
 */
public class HistoryCommand implements Command {
    private final QueryHistory history;

    /**
     * @param history the history to read from
     */
    public HistoryCommand(QueryHistory history) {
        this.history = history;
    }

    @Override
    public String name() {
        return "history";
    }

    @Override
    public String description() {
        return "Shows the search history";
    }

    @Override
    public String run(String input) {
        List<String> entries = history.recent();

        if (entries.isEmpty()) {
            return "No history yet.";
        }

        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < entries.size(); i++) {
            sb.append(i + 1).append(". ").append(entries.get(i)).append("\n");
        }
        return sb.toString().stripTrailing();
    }
}