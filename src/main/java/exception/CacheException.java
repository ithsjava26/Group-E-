package exception;

/**
 * Redis is unreachable or a cache entry could not be read. Callers treat it as a cache miss and continue without the cache.
 */
public class CacheException extends DocSearchException {

    public CacheException(String message) {
        super(message);
    }

    public CacheException(String message, Throwable cause) {
        super(message, cause);
    }
}