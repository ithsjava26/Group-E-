package cli;

import cache.Counter;
import cache.StatsCounter;
import com.mongodb.client.MongoDatabase;
import config.AppConfig;
import database.DocumentRepository;
import database.MongoConnection;
import ingest.ContentHasher;
import ingest.FileReaderService;
import ingest.ImportService;
import org.bson.Document;
import database.ChunkRepository;
import embedding.OllamaEmbeddingClient;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import redis.clients.jedis.JedisPooled;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class ImportCommandTest {

    private static JedisPooled redis;
    private static MongoConnection mongo;
    private static MongoDatabase database;
    private static boolean mongoReady;

    private StatsCounter statsCounter;
    private ImportCommand command;

    @TempDir
    Path tempDir;

    @BeforeAll
    static void connect() {
        AppConfig config = AppConfig.defaults();

        // Skip the whole class (instead of failing) when Redis or Mongo is not running
        redis = new JedisPooled(config.redisHost(), config.redisPort());
        boolean redisRunning;
        try {
            redisRunning = "PONG".equals(redis.ping());
        } catch (RuntimeException e) {
            redisRunning = false;
        }
        assumeTrue(redisRunning, "Redis is not running");

        // Own test database, so real data is never touched
        String testDatabaseName = "test-" + UUID.randomUUID();
        try {
            mongo = new MongoConnection(config.mongoUri(), testDatabaseName);
            database = mongo.getDatabase();
            database.runCommand(new Document("ping", 1));
            // Only set after the ping succeeded, so cleanup knows it is safe to drop
            mongoReady = true;
        } catch (RuntimeException e) {
            mongoReady = false;
        }
        assumeTrue(mongoReady, "MongoDB is not running");
    }

    @AfterAll
    static void disconnect() {
        try {
            // Only drop the test database if Mongo was reachable during setup
            if (mongoReady) {
                database.drop();
            }
        } finally {
            if (mongo != null) {
                mongo.close();
            }
            if (redis != null) {
                redis.close();
            }
        }
    }

    @BeforeEach
    void setUp() {
        // Start every test with empty collections
        database.getCollection("documents").deleteMany(new Document());
        database.getCollection("chunks").deleteMany(new Document());

        // Unique prefix so the tests never touch real keys
        String prefix = "test-" + UUID.randomUUID() + ":";
        statsCounter = new StatsCounter(redis, prefix);

        command = commandWithOllamaAt(AppConfig.defaults().ollamaUrl());
    }

    @AfterEach
    void tearDown() {
        statsCounter.reset();
    }

    @Test
    void blankInputShowsUsage() {
        assertEquals("Usage: import <path>", command.run(""));
    }

    @Test
    void emptyFolderShowsNoFilesFound() {
        assertEquals("No files found", command.run(tempDir.toString()));
    }

    @Test
    void newFileIsImportedAndCounted() throws IOException {
        Files.writeString(tempDir.resolve("a.md"), "Hello world, this is a test document.");

        String output = command.run(tempDir.toString());

        assertTrue(output.contains("a.md: IMPORTED"));
        assertTrue(output.contains("Summary: 1 imported"));
        assertEquals(1L, statsCounter.get(Counter.FILES_IMPORTED));
    }

    @Test
    void importingSameFolderAgainSkipsAndDoesNotCountAgain() throws IOException {
        Files.writeString(tempDir.resolve("a.md"), "Hello world, this is a test document.");

        command.run(tempDir.toString());
        String output = command.run(tempDir.toString());

        assertTrue(output.contains("a.md: SKIPPED"));
        assertEquals(1L, statsCounter.get(Counter.FILES_IMPORTED));
    }

    @Test
    void unsupportedFormatIsSkippedAndNotCounted() throws IOException {
        Files.writeString(tempDir.resolve("notes.docx"), "not really a docx");

        String output = command.run(tempDir.toString());

        assertTrue(output.contains("notes.docx: SKIPPED"));
        assertEquals(0L, statsCounter.get(Counter.FILES_IMPORTED));
    }

    @Test
    void importedChunksHaveTheDocumentIdAndAnEmbedding() throws IOException {
        Files.writeString(tempDir.resolve("a.md"), "Hello world, this is a test document.");

        command.run(tempDir.toString());

        Document document = database.getCollection("documents").find().first();
        Document chunk = database.getCollection("chunks").find().first();
        assertEquals(document.getObjectId("_id").toHexString(), chunk.getString("documentId"));
        assertEquals("a.md", chunk.getString("fileName"));
        assertEquals(768, chunk.getList("embedding", Double.class).size());
        assertEquals(1L, statsCounter.get(Counter.CHUNKS_IMPORTED));
    }

    @Test
    void nothingIsSavedWhenOllamaIsDown() throws IOException {
        Files.writeString(tempDir.resolve("a.md"), "Hello world, this is a test document.");
        // Port 1 is never an Ollama server, so every embedding fails
        ImportCommand withoutOllama = commandWithOllamaAt("http://localhost:1");

        String output = withoutOllama.run(tempDir.toString());

        assertTrue(output.contains("a.md: FAILED"));
        assertEquals(0, database.getCollection("documents").countDocuments());

        // With Ollama back, the same file can be imported
        assertTrue(command.run(tempDir.toString()).contains("a.md: IMPORTED"));
    }

    private ImportCommand commandWithOllamaAt(String ollamaUrl) {
        AppConfig config = AppConfig.defaults();
        ImportService importService = new ImportService(
                new FileReaderService(),
                new ContentHasher(),
                new DocumentRepository(database),
                new ChunkRepository(database),
                new OllamaEmbeddingClient(ollamaUrl, config.ollamaModel()),
                config.chunkSize(),
                config.chunkOverlap());
        return new ImportCommand(importService, statsCounter);
    }
}