package cli;

import cache.Counter;
import cache.StatsCounter;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import redis.clients.jedis.JedisPooled;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class StatsCommandTest {

    private static JedisPooled redis;
    private StatsCounter statsCounter;
    private StatsCommand command;

    @BeforeAll
    static void connectToRedis() {
        redis = new JedisPooled("localhost", 6379);

        // Skip the whole class (instead of failing) when Redis is not running
        boolean redisRunning;
        try {
            redisRunning = "PONG".equals(redis.ping());
        } catch (RuntimeException e) {
            redisRunning = false;
        }
        assumeTrue(redisRunning, "Redis is not running");
    }

    @AfterAll
    static void closeRedis() {
        redis.close();
    }

    @BeforeEach
    void setUp() {
        // Unique prefix so the tests never touch real keys
        String prefix = "test-" + UUID.randomUUID() + ":";
        statsCounter = new StatsCounter(redis, prefix);
        command = new StatsCommand(statsCounter);
    }

    @AfterEach
    void tearDown() {
        statsCounter.reset();
    }

    @Test
    void showsEveryCounterWithZeroAtStart() {
        String output = command.run("");

        assertTrue(output.contains("SEARCHES: 0"));
        assertTrue(output.contains("CACHE_HITS: 0"));
        assertTrue(output.contains("CACHE_MISSES: 0"));
        assertTrue(output.contains("FILES_IMPORTED: 0"));
        assertTrue(output.contains("CHUNKS_IMPORTED: 0"));
    }

    @Test
    void showsCurrentValues() {
        statsCounter.increment(Counter.SEARCHES);
        statsCounter.increment(Counter.SEARCHES);
        statsCounter.incrementBy(Counter.CHUNKS_IMPORTED, 7);

        String output = command.run("");

        assertTrue(output.contains("SEARCHES: 2"));
        assertTrue(output.contains("CHUNKS_IMPORTED: 7"));
        assertTrue(output.contains("FILES_IMPORTED: 0"));
    }

    @Test
    void printsOneLinePerCounter() {
        String output = command.run("");

        assertEquals(Counter.values().length, output.split("\n").length);
    }
}