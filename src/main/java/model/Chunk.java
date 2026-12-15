package model;

/**
 * Represents a segment of a source document created during document processing.
 * A chunk identifies the source document it belongs to, its position within that
 * document, and the text content contained in that segment.
 */
public record Chunk(
        String id,
        String documentId,
        int chunkIndex,
        String content
) {
}
