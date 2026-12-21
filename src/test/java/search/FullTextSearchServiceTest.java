package search;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoDatabase;
import model.SearchHit;
import org.bson.Document;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Runs against the real MongoDB from docker compose, in its own temporary database.
 * Skipped when MongoDB is not running.
 */
class FullTextSearchServiceTest {

    private static final String URI = "mongodb://localhost:27017/?directConnection=true&serverSelectionTimeoutMS=2000";

    private MongoClient client;
    private MongoDatabase database;
    private FullTextSearchService service;

    @BeforeEach
    void setUp() {
        client = MongoClients.create(URI);
        database = client.getDatabase("test_fulltext_" + UUID.randomUUID().toString().substring(0, 8));
        assumeTrue(mongoIsRunning(), "MongoDB not running, skipping");

        database.getCollection("documents").insertMany(List.of(
                new Document("fileName", "cooking-pasta.md")
                        .append("content", "Boil the pasta in a big pot of salted water. Pasta needs space."),
                new Document("fileName", "cats.md")
                        .append("content", "Cats sleep most of the day and hunt at night."),
                new Document("fileName", "dogs.md")
                        .append("content", "Dogs are loyal and love long walks.")));
        service = new FullTextSearchService(database);
    }

    @AfterEach
    void tearDown() {
        if (service != null) {
            database.drop();
        }
        client.close();
    }

    @Test
    void findsTheDocumentWithTheWord() {
        List<SearchHit> hits = service.search("pasta", 5);

        assertEquals(1, hits.size());
        assertEquals("cooking-pasta.md", hits.getFirst().fileName());
        assertTrue(hits.getFirst().score() > 0);
        assertTrue(hits.getFirst().text().toLowerCase().contains("pasta"));
    }

    @Test
    void bestMatchComesFirst() {
        List<SearchHit> hits = service.search("cats dogs walks", 5);

        assertEquals("dogs.md", hits.getFirst().fileName());   // matches two of the words
    }

    @Test
    void phraseInQuotesMustMatchExactly() {
        assertEquals(1, service.search("\"long walks\"", 5).size());
        assertEquals(0, service.search("\"long night\"", 5).size());
    }

    @Test
    void noMatchGivesEmptyList() {
        assertTrue(service.search("football", 5).isEmpty());
    }

    @Test
    void topNLimitsTheNumberOfHits() {
        assertEquals(1, service.search("cats dogs pasta", 1).size());
    }

    private boolean mongoIsRunning() {
        try {
            database.runCommand(new Document("ping", 1));
            return true;
        } catch (RuntimeException e) {
            return false;
        }
    }
}