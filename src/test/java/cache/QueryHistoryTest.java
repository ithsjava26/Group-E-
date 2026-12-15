package cache;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import redis.clients.jedis.JedisPooled;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class QueryHistoryTest {

    private JedisPooled redis;
    private QueryHistory history;

    @BeforeEach
    void setUp() {
        redis = RedisTestSupport.connect();
        assumeTrue(RedisTestSupport.isRunning(redis), "Redis not running, skipping");
        history = new QueryHistory(redis, RedisTestSupport.uniquePrefix(), 3);
    }

    @AfterEach
    void tearDown() {
        if (history != null) {
            history.clear();
        }
        redis.close();
    }

    @Test
    void newestComesFirst() {
        history.add("search mongodb");
        history.add("vsearch how do we name variables");

        assertEquals(List.of("vsearch how do we name variables", "search mongodb"), history.recent());
    }

    @Test
    void keepsOnlyMaxSizeEntries() {
        history.add("search one");
        history.add("search two");
        history.add("search three");
        history.add("search four");

        assertEquals(List.of("search four", "search three", "search two"), history.recent());
    }

    @Test
    void repeatedSearchMovesToTopWithoutDuplicate() {
        history.add("search one");
        history.add("search two");
        history.add("search one");

        assertEquals(List.of("search one", "search two"), history.recent());
    }

    @Test
    void blankEntriesAreIgnored() {
        history.add("   ");
        history.add(null);

        assertTrue(history.recent().isEmpty());
    }

    @Test
    void getUsesNumbersFromHistoryCommand() {
        history.add("search first");
        history.add("search second");

        assertEquals(Optional.of("search second"), history.get(1));
        assertEquals(Optional.of("search first"), history.get(2));
    }

    @Test
    void getOutOfRangeIsEmpty() {
        history.add("search only");

        assertEquals(Optional.empty(), history.get(0));
        assertEquals(Optional.empty(), history.get(2));
        assertEquals(Optional.empty(), history.get(99));
    }

    @Test
    void maxSizeMustBePositive() {
        assertThrows(IllegalArgumentException.class, () -> new QueryHistory(redis, "x:", 0));
    }
}