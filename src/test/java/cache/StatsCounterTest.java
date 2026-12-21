package cache;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import redis.clients.jedis.JedisPooled;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class StatsCounterTest {

    private JedisPooled redis;
    private StatsCounter stats;

    @BeforeEach
    void setUp() {
        redis = RedisTestSupport.connect();
        assumeTrue(RedisTestSupport.isRunning(redis), "Redis not running, skipping");
        stats = new StatsCounter(redis, RedisTestSupport.uniquePrefix());
    }

    @AfterEach
    void tearDown() {
        if (stats != null) {
            stats.reset();
        }
        redis.close();
    }

    @Test
    void newCounterStartsAtZero() {
        assertEquals(0, stats.get(Counter.SEARCHES));
    }

    @Test
    void incrementReturnsNewValue() {
        assertEquals(1, stats.increment(Counter.SEARCHES));
        assertEquals(2, stats.increment(Counter.SEARCHES));
        assertEquals(2, stats.get(Counter.SEARCHES));
    }

    @Test
    void incrementByAddsAmount() {
        stats.incrementBy(Counter.CHUNKS_IMPORTED, 12);
        stats.incrementBy(Counter.CHUNKS_IMPORTED, 3);

        assertEquals(15, stats.get(Counter.CHUNKS_IMPORTED));
    }

    @Test
    void countersAreIndependent() {
        stats.increment(Counter.CACHE_HITS);

        assertEquals(1, stats.get(Counter.CACHE_HITS));
        assertEquals(0, stats.get(Counter.CACHE_MISSES));
    }

    @Test
    void allContainsEveryCounter() {
        stats.increment(Counter.CACHE_MISSES);

        Map<Counter, Long> all = stats.all();

        assertEquals(Counter.values().length, all.size());
        assertEquals(1L, (long) all.get(Counter.CACHE_MISSES));
        assertEquals(0L, (long) all.get(Counter.SEARCHES));
    }

    @Test
    void resetSetsEverythingToZero() {
        stats.increment(Counter.SEARCHES);
        stats.incrementBy(Counter.CHUNKS_IMPORTED, 5);

        stats.reset();

        assertEquals(0, stats.get(Counter.SEARCHES));
        assertEquals(0, stats.get(Counter.CHUNKS_IMPORTED));
    }
}