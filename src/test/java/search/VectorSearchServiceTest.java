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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Runs $vectorSearch against the real MongoDB from docker compose, in its own temporary database.
 * Uses short made-up vectors, so Ollama is not needed. Skipped when MongoDB is not running.
 */
class VectorSearchServiceTest {

    private static final String URI = "mongodb://localhost:27017/?directConnection=true&serverSelectionTimeoutMS=2000";

    private MongoClient client;
    private MongoDatabase database;
    private VectorSearchService service;

    @BeforeEach
    void setUp() {
        client = MongoClients.create(URI);
        database = client.getDatabase("test_vector_" + UUID.randomUUID().toString().substring(0, 8));
        assumeTrue(mongoIsRunning(), "MongoDB not running, skipping");
        service = new VectorSearchService(database);
    }

    @AfterEach
    void tearDown() {
        if (service != null) {
            database.drop();
        }
        client.close();
    }

    @Test
    void closestChunkComesFirstWithAllFields() {
        insertChunks();

        List<SearchHit> hits = service.search(List.of(0.9, 0.1, 0.0), 3);

        assertEquals(3, hits.size());
        SearchHit best = hits.getFirst();
        assertEquals("cooking-pasta.md", best.fileName());
        assertEquals("Boil the pasta.", best.text());
        assertEquals(2, best.chunkIndex());
        assertEquals("doc-pasta", best.documentId());
        assertTrue(best.score() > hits.get(1).score());
        assertTrue(best.score() <= 1.0);
    }

    @Test
    void topNLimitsTheNumberOfHits() {
        insertChunks();

        assertEquals(1, service.search(List.of(0.9, 0.1, 0.0), 1).size());
    }

    @Test
    void noChunksGivesEmptyList() {
        assertTrue(service.search(List.of(1.0, 0.0, 0.0), 5).isEmpty());
    }

    @Test
    void invalidInputThrowsException() {
        assertThrows(IllegalArgumentException.class, () -> service.search(List.of(), 5));
        assertThrows(IllegalArgumentException.class, () -> service.search(List.of(1.0, 0.0, 0.0), 0));
    }

    private void insertChunks() {
        database.getCollection("chunks").insertMany(List.of(
                chunk("doc-cats", "cats.md", 0, "Cats sleep.", List.of(0.0, 1.0, 0.0)),
                chunk("doc-pasta", "cooking-pasta.md", 2, "Boil the pasta.", List.of(1.0, 0.0, 0.0)),
                chunk("doc-java", "java-programming.md", 1, "Java is typed.", List.of(0.0, 0.0, 1.0))));
    }

    private static Document chunk(String documentId, String fileName, int index, String content, List<Double> vector) {
        return new Document("documentId", documentId)
                .append("fileName", fileName)
                .append("chunkIndex", index)
                .append("content", content)
                .append("embedding", vector);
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