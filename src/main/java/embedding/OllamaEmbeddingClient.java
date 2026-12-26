package embedding;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import exception.EmbeddingException;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Creates embedding vectors from text using a local Ollama model.
 */
public class OllamaEmbeddingClient {

    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(60);
    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(5);

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(CONNECT_TIMEOUT)
            .build();
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final URI embedUri;
    private final String model;

    /**
     * @param baseUrl address of the Ollama server, from AppConfig.ollamaUrl()
     * @param model   name of the embedding model, from AppConfig.ollamaModel()
     */
    public OllamaEmbeddingClient(String baseUrl, String model) {
        String base = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        this.embedUri = URI.create(base + "/api/embed");
        this.model = model;
    }

    public List<Double> embed(String text) {
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("Text must not be empty");
        }

        try {

            String body = objectMapper.writeValueAsString(Map.of("model", model, "input", text));

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(embedUri)
                    .timeout(REQUEST_TIMEOUT)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(body))
                    .build();

            HttpResponse<String> response =
                    httpClient.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() != 200) {
                throw new EmbeddingException("Ollama returned status " + response.statusCode()
                        + ". Is the model '" + model + "' pulled?");
            }


            JsonNode vectorNode = objectMapper.readTree(response.body()).path("embeddings").get(0);
            if (vectorNode == null) {
                throw new EmbeddingException("Ollama response contained no embedding");
            }

            List<Double> vector = new ArrayList<>();
            for (JsonNode value : vectorNode) {
                vector.add(value.asDouble());
            }
            return vector;

        } catch (IOException e) {
            throw new EmbeddingException(
                    "Could not reach Ollama at " + embedUri + " (is it running, or did the request time out?)", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new EmbeddingException("Embedding request was interrupted", e);
        }
    }
}