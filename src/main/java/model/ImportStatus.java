package model;

/**
 * Represents the outcome of an import operation for a source document.
 * The status indicates whether the document was successfully imported, ignored,
 * refreshed from an existing record, identified as a duplicate, or rejected due
 * to an error.
 */
public enum ImportStatus {
    IMPORTED,
    SKIPPED,
    UPDATED,
    DUPLICATE,
    FAILED
}
