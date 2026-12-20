package cli;

import cache.QueryHistory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import redis.clients.jedis.JedisPooled;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class HistoryCommandTest {

    private static JedisPooled redis;
    private QueryHistory history;
    private HistoryCommand command;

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
        history = new QueryHistory(redis, prefix, 20);
        command = new HistoryCommand(history);
    }

    @AfterEach
    void tearDown() {
        history.clear();
    }

    @Test
    void emptyHistoryGivesMessage() {
        assertEquals("No history yet.", command.run(""));
    }

    @Test
    void listsEntriesNewestFirstWithNumbers() {
        history.add("search cats");
        history.add("vsearch dogs");

        assertEquals("1. vsearch dogs\n2. search cats", command.run(""));
    }

    @Test
    void numbersMatchHistoryGet() {
        history.add("search cats");
        history.add("vsearch dogs");

        // Number 2 in the list must be the same entry that get(2) returns
        assertEquals("search cats", history.get(2).orElseThrow());
        assertEquals("vsearch dogs", history.get(1).orElseThrow());
    }

    @Test
    void repeatedEntryMovesToTopWithoutDuplicate() {
        history.add("search cats");
        history.add("vsearch dogs");
        history.add("search cats");

        assertEquals("1. search cats\n2. vsearch dogs", command.run(""));
    }
}