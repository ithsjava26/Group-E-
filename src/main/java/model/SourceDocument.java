package model;

import java.time.Instant;

/**
 * Represents a source document imported into the system.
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
