package repository;

/**
 * User-facing persistence failure with a clear message.
 */
public class RepositoryException extends RuntimeException {

    /**
     * Creates a repository exception with a message.
     *
     * @param message error message
     */
    public RepositoryException(String message) {
        super(message);
    }

    /**
     * Creates a repository exception with a message and cause.
     *
     * @param message error message
     * @param cause root cause
     */
    public RepositoryException(String message, Throwable cause) {
        super(message, cause);
    }
}
