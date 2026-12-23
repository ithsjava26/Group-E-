package cli;

import model.SearchHit;
import model.SearchMode;
import search.SearchOutcome;

import java.util.List;
import java.util.Locale;

/**
 * Turns a SearchOutcome into the text shown in the CLI, including where the result came from.
 */
final class SearchResultPrinter {

    private SearchResultPrinter() {
    }

    static String print(SearchOutcome outcome) {
        StringBuilder out = new StringBuilder();
        boolean vector = outcome.result().mode() == SearchMode.VECTOR;
        List<SearchHit> hits = outcome.result().hits();

        out.append(vector ? "Vector search" : "Full-text search")
                .append(" for \"").append(outcome.result().query()).append("\"\n");

        if (hits.isEmpty()) {
            out.append(vector
                    ? "  No results. Vector search needs imported chunks with embeddings: try 'import testdata'. Just imported? Wait a few seconds and search again.\n"
                    : "  No results.\n");
        }
        for (int i = 0; i < hits.size(); i++) {
            SearchHit hit = hits.get(i);
            out.append(String.format(Locale.ROOT, "%n  %d. %s", i + 1, hit.fileName()));
            if (hit.chunkIndex() >= 0) {
                out.append("  (chunk ").append(hit.chunkIndex()).append(")");
            }
            out.append(String.format(Locale.ROOT, "  %s %.3f%n", vector ? "similarity" : "score", hit.score()));
            out.append("     ").append(hit.text()).append("\n");
        }

        out.append("\n").append(source(outcome));
        return out.toString();
    }

    private static String source(SearchOutcome outcome) {
        String timing = " (" + outcome.millis() + " ms)";
        if (outcome.result().fromCache()) {
            return "Source: Redis cache, HIT" + timing + ", expires in " + outcome.ttlSeconds() + " s";
        }
        String line = "Source: MongoDB, cache MISS" + timing;
        if (outcome.ttlSeconds() > 0) {
            line += ", saved in Redis cache for " + outcome.ttlSeconds() + " s";
        } else if (outcome.result().hits().isEmpty()) {
            line += ", empty result not cached";
        } else {
            line += ", Redis not available, result not cached";
        }
        if (outcome.result().mode() == SearchMode.VECTOR) {
            line += "\nQuery embedding: " + (outcome.embeddingCached() ? "from Redis cache" : "computed by Ollama");
        }
        return line;
    }
}