package cache;

/**
 * The Redis counters we track with INCR. Each one is stored under its own key, for example "stats:searches".
 */
public enum Counter {

    SEARCHES("searches"),
    CACHE_HITS("cache:hits"),
    CACHE_MISSES("cache:misses"),
    FILES_IMPORTED("files:imported"),
    CHUNKS_IMPORTED("chunks:imported");

    private final String keyName;

    Counter(String keyName) {
        this.keyName = keyName;
    }

    public String keyName() {
        return keyName;
    }
}