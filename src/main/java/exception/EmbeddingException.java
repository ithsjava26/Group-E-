package exception;

/**
 * Ollama is unreachable or returned something we cannot use.
 */
public class EmbeddingException extends DocSearchException {

    public EmbeddingException(String message) {
        super(message);
    }

    public EmbeddingException(String message, Throwable cause) {
        super(message, cause);
    }
}