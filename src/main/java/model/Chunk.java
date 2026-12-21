package model;

import java.util.List;

/**
 * Represents a text segment from a source document, including its position and embedding.
 */
public record Chunk(
        String id,
        String documentId,
        String fileName,
        int chunkIndex,
        String content,
        List<Double> embedding
) {
}
