package exception;

public class DocSearchException extends RuntimeException {
    public DocSearchException(String message) {
        super(message);
    }

    public DocSearchException(String message, Throwable cause) {
        super(message, cause);
    }
}