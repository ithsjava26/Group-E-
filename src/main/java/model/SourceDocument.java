package model;

import java.time.Instant;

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
