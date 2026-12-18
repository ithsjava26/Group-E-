package cli;

import cache.QueryHistory;

import java.util.List;

public class HistoryCommand implements Command {
    private final QueryHistory history;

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
