package cli;

import cache.Counter;
import cache.StatsCounter;

import java.util.Map;

/**
 * Shows the usage counters kept in Redis, for example the number of searches
 * and cache hits and misses.
 */
public class StatsCommand implements Command {

    private final StatsCounter statsCounter;

    public StatsCommand(StatsCounter statsCounter) {
        this.statsCounter = statsCounter;
    }

    @Override
    public String name() {
        return "stats";
    }

    @Override
    public String description() {
        return "Show usage statistics";
    }

    @Override
    public String run(String input) {
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<Counter, Long> entry : statsCounter.all().entrySet()) {
            sb.append(entry.getKey().name()).append(": ").append(entry.getValue()).append("\n");
        }
        return sb.toString().stripTrailing();
    }
}