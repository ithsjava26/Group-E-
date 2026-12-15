package model;

/**
 * Describes the outcome of importing a source document.
 * The result identifies the processed file, reports the import status, provides
 * an accompanying message, and records the number of chunks produced during
 * processing.
 */
public record ImportResult(
        String fileName,
        ImportStatus status,
        String message,
        int chunkCount
) {
}
