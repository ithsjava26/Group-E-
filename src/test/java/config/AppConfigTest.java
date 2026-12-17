package config;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AppConfigTest {

    @Test
    void defaultsUseExpectedValues() {
        AppConfig config = AppConfig.defaults();

        assertEquals("mongodb://localhost:27017/?directConnection=true", config.mongoUri());
        assertEquals("document_storage", config.mongoDatabase());
        assertEquals("localhost", config.redisHost());
        assertEquals(6379, config.redisPort());
        assertEquals("http://localhost:11434", config.ollamaUrl());
        assertEquals("nomic-embed-text", config.ollamaModel());
        assertEquals(250, config.chunkSize());
        assertEquals(30, config.chunkOverlap());
    }

    @Test
    void environmentValuesOverrideDefaults() {
        AppConfig config = AppConfig.fromEnvironment(Map.of(
                "REDIS_PORT", "6380",
                "CHUNK_SIZE", "300"));

        assertEquals(6380, config.redisPort());
        assertEquals(300, config.chunkSize());
        // Untouched values keep their defaults
        assertEquals("localhost", config.redisHost());
    }

    @Test
    void blankValueFallsBackToDefault() {
        AppConfig config = AppConfig.fromEnvironment(Map.of("MONGO_URI", "   "));

        assertEquals("mongodb://localhost:27017/?directConnection=true", config.mongoUri());
    }

    @Test
    void nonNumericPortThrowsAndNamesTheVariable() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> AppConfig.fromEnvironment(Map.of("REDIS_PORT", "abc")));

        assertTrue(e.getMessage().contains("REDIS_PORT"));
    }

    @Test
    void portBelowRangeThrows() {
        assertThrows(IllegalArgumentException.class,
                () -> AppConfig.fromEnvironment(Map.of("REDIS_PORT", "0")));
    }

    @Test
    void portAboveRangeThrows() {
        assertThrows(IllegalArgumentException.class,
                () -> AppConfig.fromEnvironment(Map.of("REDIS_PORT", "99999")));
    }

    @Test
    void zeroChunkSizeThrows() {
        assertThrows(IllegalArgumentException.class,
                () -> AppConfig.fromEnvironment(Map.of(
                        "CHUNK_SIZE", "0",
                        "CHUNK_OVERLAP", "0")));
    }

    @Test
    void overlapEqualToChunkSizeThrows() {
        assertThrows(IllegalArgumentException.class,
                () -> AppConfig.fromEnvironment(Map.of(
                        "CHUNK_SIZE", "100",
                        "CHUNK_OVERLAP", "100")));
    }

    @Test
    void overlapGreaterThanChunkSizeThrows() {
        assertThrows(IllegalArgumentException.class,
                () -> AppConfig.fromEnvironment(Map.of(
                        "CHUNK_SIZE", "100",
                        "CHUNK_OVERLAP", "101")));
    }

    @Test
    void negativeOverlapThrows() {
        assertThrows(IllegalArgumentException.class,
                () -> AppConfig.fromEnvironment(Map.of("CHUNK_OVERLAP", "-1")));
    }
}