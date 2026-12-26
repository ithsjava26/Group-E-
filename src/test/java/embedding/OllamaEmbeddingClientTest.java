package embedding;

import com.sun.net.httpserver.HttpServer;
import config.AppConfig;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class OllamaEmbeddingClientTest {

    private static final AppConfig CONFIG = AppConfig.defaults();

    private final OllamaEmbeddingClient client =
            new OllamaEmbeddingClient(CONFIG.ollamaUrl(), CONFIG.ollamaModel());

    @Test
    void usesTheUrlAndModelItWasGiven() throws IOException {
        // A tiny fake Ollama on a random free port: proves that nothing is hardcoded
        AtomicReference<String> path = new AtomicReference<>();
        AtomicReference<String> body = new AtomicReference<>();
        HttpServer server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        server.createContext("/", exchange -> {
            path.set(exchange.getRequestURI().getPath());
            body.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            byte[] answer = "{\"embeddings\": [[0.1, 0.2]]}".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, answer.length);
            exchange.getResponseBody().write(answer);
            exchange.close();
        });
        server.start();

        try {
            String url = "http://localhost:" + server.getAddress().getPort();
            List<Double> vector = new OllamaEmbeddingClient(url, "my-model").embed("hello");

            assertEquals(List.of(0.1, 0.2), vector);
            assertEquals("/api/embed", path.get());
            assertTrue(body.get().contains("my-model"));
        } finally {
            server.stop(0);
        }
    }

    @Test
    void emptyTextThrowsException() {
        assertThrows(IllegalArgumentException.class, () -> client.embed(""));
    }

    @Test
    void blankTextThrowsException() {
        assertThrows(IllegalArgumentException.class, () -> client.embed("   "));
    }

    @Test
    void nullTextThrowsException() {
        assertThrows(IllegalArgumentException.class, () -> client.embed(null));
    }

    @Test
    void embeddingHasExpectedSize() {
        assumeTrue(ollamaIsReady(), "Ollama or model not available, skipping test");

        List<Double> vector = client.embed("hello");

        assertEquals(768, vector.size());
    }

    @Test
    void sameTextGivesSameEmbedding() {
        assumeTrue(ollamaIsReady(), "Ollama or model not available, skipping test");

        List<Double> first = client.embed("We store documents in MongoDB");
        List<Double> second = client.embed("We store documents in MongoDB");

        assertTrue(cosine(first, second) > 0.999);
    }

    @Test
    void similarTextsAreCloserThanDifferentTexts() {
        assumeTrue(ollamaIsReady(), "Ollama or model not available, skipping test");

        List<Double> cat = client.embed("The cat sleeps on the sofa");
        List<Double> kitten = client.embed("A kitten is napping on the couch");
        List<Double> finance = client.embed("The stock market fell sharply today");

        assertTrue(cosine(cat, kitten) > cosine(cat, finance));
    }

    private static boolean ollamaIsReady() {
        try {
            HttpClient http = HttpClient.newHttpClient();
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(CONFIG.ollamaUrl() + "/api/tags"))
                    .timeout(Duration.ofSeconds(2))
                    .GET()
                    .build();
            HttpResponse<String> response =
                    http.send(request, HttpResponse.BodyHandlers.ofString());
            return response.statusCode() == 200 && response.body().contains(CONFIG.ollamaModel());
        } catch (Exception e) {
            return false;
        }
    }

    private static double cosine(List<Double> a, List<Double> b) {
        double dot = 0, normA = 0, normB = 0;
        for (int i = 0; i < a.size(); i++) {
            dot += a.get(i) * b.get(i);
            normA += a.get(i) * a.get(i);
            normB += b.get(i) * b.get(i);
        }
        return dot / (Math.sqrt(normA) * Math.sqrt(normB));
    }
}