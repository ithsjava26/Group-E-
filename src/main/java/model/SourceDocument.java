package model;

import java.time.Instant;

/**
 * Represents a source document imported into the system for processing.
 * A source document captures identifying file metadata, the document content,
 * a content hash used for comparison or duplicate detection, and timestamps
 * describing when the document record was created and last updated.
 */
public record SourceDocument(
        String id,
        String fileName,
        String filePath,
        String fileType,
        String content,
        String contentHash,
        Instant createdAt,
        Instant updatedAt
) {
}
