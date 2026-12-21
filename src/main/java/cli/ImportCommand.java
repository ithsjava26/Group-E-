package cli;

import cache.Counter;
import cache.StatsCounter;
import ingest.ImportService;
import model.ImportResult;
import model.ImportStatus;

import java.nio.file.Path;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.StringJoiner;

/**
 * Imports a single file or a whole folder through {@link ImportService}.
 * Prints one line per file (name, status and message) followed by a summary,
 * and counts imported files and chunks in {@link StatsCounter}.
 * When a file was imported or updated, it also runs {@code onDataChanged}
 * (in the app: clear the search cache, so no outdated results are shown).
 */
public class ImportCommand implements Command {

    private final ImportService importService;
    private final StatsCounter statsCounter;
    private final Runnable onDataChanged;

    /**
     * @param importService service that reads, hashes and stores the files
     * @param statsCounter  counter that is increased for every imported or updated file
     */
    public ImportCommand(ImportService importService, StatsCounter statsCounter) {
        this(importService, statsCounter, () -> { });
    }

    /**
     * @param importService service that reads, hashes and stores the files
     * @param statsCounter  counter that is increased for every imported or updated file
     * @param onDataChanged runs once after an import that added or changed a file
     */
    public ImportCommand(ImportService importService, StatsCounter statsCounter, Runnable onDataChanged) {
        this.importService = importService;
        this.statsCounter = statsCounter;
        this.onDataChanged = onDataChanged;
    }

    @Override
    public String name() {
        return "import";
    }

    @Override
    public String description() {
        return "Import a file or folder, for example: import testdata";
    }

    @Override
    public String run(String input) {
        if (input == null || input.isBlank()) {
            return "Usage: import <path>";
        }

        List<ImportResult> results = importService.importPath(Path.of(input.trim()));
        if (results.isEmpty()) {
            return "No files found";
        }

        StringBuilder sb = new StringBuilder();
        Map<ImportStatus, Integer> totals = new EnumMap<>(ImportStatus.class);
        boolean statsFailed = false;
        boolean dataChanged = false;

        for (ImportResult result : results) {
            sb.append(result.fileName()).append(": ")
                    .append(result.status()).append(" - ")
                    .append(result.message()).append("\n");

            totals.merge(result.status(), 1, Integer::sum);

            if (result.status() == ImportStatus.IMPORTED || result.status() == ImportStatus.UPDATED) {
                dataChanged = true;
                try {
                    statsCounter.increment(Counter.FILES_IMPORTED);
                    statsCounter.incrementBy(Counter.CHUNKS_IMPORTED, result.chunkCount());
                } catch (RuntimeException e) {
                    // The files are already saved, so keep the results and warn instead of failing
                    statsFailed = true;
                }
            }
        }

        if (dataChanged) {
            try {
                onDataChanged.run();
            } catch (RuntimeException e) {
                statsFailed = true;
            }
        }

        StringJoiner summary = new StringJoiner(", ", "Summary: ", "");
        totals.forEach((status, count) -> summary.add(count + " " + status.name().toLowerCase()));
        sb.append(summary);

        if (statsFailed) {
            sb.append("\nWarning: could not update statistics or clear the search cache (is Redis running?)");
        }

        return sb.toString();
    }
}