package exception;

/**
 * Indicates that a storage-related operation failed.
 * This exception is used to report errors encountered while reading from,
 * writing to, updating, or otherwise accessing the application's storage layer.
 */
public class StorageException extends DocSearchException {

    public StorageException(String message) {

        super(message);
    }

    public StorageException(String message, Throwable cause) {
        super(message, cause);
    }
}
