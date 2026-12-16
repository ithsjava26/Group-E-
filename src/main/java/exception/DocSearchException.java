package exception;

/**
 * Base unchecked exception for errors that occur within the document search
 * application.
 * This exception provides a common parent type for application-specific
 * failures and may be used directly or extended by more specific exception
 * types. It supports both a detail message and an underlying cause to preserve
 * failure context.
 */
public class DocSearchException extends RuntimeException {
    public DocSearchException(String message) {
        super(message);
    }

    public DocSearchException(String message, Throwable cause) {
        super(message, cause);
    }
}