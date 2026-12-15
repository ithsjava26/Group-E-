package embedding;

import org.junit.jupiter.api.Test;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class OllamaEmbeddingClientTest {

    private final OllamaEmbeddingClient client = new OllamaEmbeddingClient();
    private static final String MODEL = "nomic-embed-text";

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
                    .uri(URI.create("http://localhost:11434/api/tags"))
                    .timeout(Duration.ofSeconds(2))
                    .GET()
                    .build();
            HttpResponse<String> response =
                    http.send(request, HttpResponse.BodyHandlers.ofString());
            return response.statusCode() == 200 && response.body().contains(MODEL);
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