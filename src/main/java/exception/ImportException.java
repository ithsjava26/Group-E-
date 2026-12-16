package exception;

/**
 * Indicates that an import operation failed.
 * This exception is used to report errors encountered while importing
 * documents, metadata, or other data into the document search application.
 */
public class ImportException extends DocSearchException {

    public ImportException(String message) {
        super(message);
    }

    public ImportException(String message, Throwable cause) {
        super(message, cause);
    }
}