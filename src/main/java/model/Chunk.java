package model;

/**
 * Represents a segment of a source document created during document processing.
 * A chunk identifies the source document it belongs to, its position within that
 * document, and the text content contained in that segment.
 */
public record Chunk(
        int id,
        int documentId,
        int chunkIndex,
        String content
) {
}
