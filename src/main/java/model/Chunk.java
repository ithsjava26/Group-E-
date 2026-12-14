package model;

public record Chunk(
        String id,
        String documentId,
        int chunkIndex,
        String content
) {
}
