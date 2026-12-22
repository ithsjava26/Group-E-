package search;

import model.SearchHit;

import java.util.Comparator;
import java.util.List;

/**
 * Ranks chunks by how similar their embedding is to a query embedding.
 */
public class VectorSearchService {

    /**
     * A chunk that can be searched: its text, where it comes from and its embedding.
     */
    public record Candidate(String fileName, String text, List<Double> embedding,
                            int chunkIndex, String documentId) {
    }

    /**
     * Returns the {@code topN} candidates that are most similar to the query, best first.
     */
    public List<SearchHit> rank(List<Double> queryVector, List<Candidate> candidates, int topN) {
        if (queryVector == null || queryVector.isEmpty()) {
            throw new IllegalArgumentException("Query vector must not be empty");
        }
        if (topN <= 0) {
            throw new IllegalArgumentException("topN must be greater than 0");
        }
        if (candidates == null || candidates.isEmpty()) {
            return List.of();
        }

        return candidates.stream()
                .map(c -> new SearchHit(
                        c.fileName(),
                        c.text(),
                        cosine(queryVector, c.embedding()),
                        c.chunkIndex(),
                        c.documentId()))
                .sorted(Comparator.comparingDouble(SearchHit::score).reversed())
                .limit(topN)
                .toList();
    }

    /**
     * Cosine similarity between two vectors: 1 means the same direction, 0 unrelated.
     */
    public static double cosine(List<Double> a, List<Double> b) {
        if (a.size() != b.size()) {
            throw new IllegalArgumentException("Vectors must have the same length");
        }

        double dot = 0;
        double normA = 0;
        double normB = 0;
        for (int i = 0; i < a.size(); i++) {
            dot += a.get(i) * b.get(i);
            normA += a.get(i) * a.get(i);
            normB += b.get(i) * b.get(i);
        }

        if (normA == 0 || normB == 0) {
            return 0;
        }
        return dot / (Math.sqrt(normA) * Math.sqrt(normB));
    }
}