package config;

import java.util.Map;

/**
 * Application settings: where MongoDB, Redis and Ollama are, which embedding model to use,
 * and how documents are split into chunks.
 *
 * @param mongoUri      connection string for MongoDB
 * @param mongoDatabase name of the MongoDB database
 * @param redisHost     host name of the Redis server
 * @param redisPort     port of the Redis server, between 1 and 65535
 * @param ollamaUrl     base address of the Ollama server
 * @param ollamaModel   name of the embedding model
 * @param chunkSize     maximum number of words in a chunk, greater than 0
 * @param chunkOverlap  number of words shared between two chunks, 0 or more and less than chunkSize
 */
public record AppConfig(String mongoUri, String mongoDatabase, String redisHost, int redisPort,
                        String ollamaUrl, String ollamaModel, int chunkSize, int chunkOverlap) {

    public AppConfig {
        requireText(mongoUri, "mongoUri");
        requireText(mongoDatabase, "mongoDatabase");
        requireText(redisHost, "redisHost");
        requireText(ollamaUrl, "ollamaUrl");
        requireText(ollamaModel, "ollamaModel");

        requirePort(redisPort);
        requireChunkSize(chunkSize);
        requireValidOverlap(chunkOverlap, chunkSize);
    }

    private static void requireText(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " must not be empty");
        }
    }

    private static void requirePort(int redisPort) {
        if (redisPort < 1 || redisPort > 65535) {
            throw new IllegalArgumentException(
                    "redisPort must be between 1 and 65535, but was " + redisPort);
        }
    }

    private static void requireChunkSize(int chunkSize) {
        if (chunkSize < 1) {
            throw new IllegalArgumentException(
                    "chunkSize must be greater than 0, but was " + chunkSize);
        }
    }

    private static void requireValidOverlap(int chunkOverlap, int chunkSize) {
        if (chunkOverlap < 0 || chunkOverlap >= chunkSize) {
            throw new IllegalArgumentException(
                    "chunkOverlap must be 0 or more and less than chunkSize (" + chunkSize
                            + "), but was " + chunkOverlap);
        }
    }

    /** Builds a config from environment variables, using defaults for missing ones. */
    public static AppConfig fromEnvironment(Map<String, String> env) {
        return new AppConfig(
                text(env, "MONGO_URI", "mongodb://localhost:27017/?directConnection=true"),
                text(env, "MONGO_DATABASE", "document_storage"),
                text(env, "REDIS_HOST", "localhost"),
                number(env, "REDIS_PORT", 6379),
                text(env, "OLLAMA_URL", "http://localhost:11434"),
                text(env, "OLLAMA_MODEL", "nomic-embed-text"),
                number(env, "CHUNK_SIZE", 250),
                number(env, "CHUNK_OVERLAP", 30));
    }

    /** Convenience for tests and local runs: all default values. */
    public static AppConfig defaults() {
        return fromEnvironment(Map.of());
    }

    private static String text(Map<String, String> env, String name, String defaultValue) {
        String value = env.get(name);
        return (value == null || value.isBlank()) ? defaultValue : value.trim();
    }

    private static int number(Map<String, String> env, String name, int defaultValue) {
        String value = env.get(name);
        if (value == null || value.isBlank()) {
            return defaultValue;
        }
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(name + " must be a number, but was " + value, e);
        }
    }
}