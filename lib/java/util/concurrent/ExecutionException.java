package java.util.concurrent;

// A task threw an exception (java.util.concurrent.ExecutionException).
/**
 * Thrown when the computation of a task fails.
 */
public class ExecutionException extends Exception {
    public ExecutionException(String message) {
        super(message);
    }

    public ExecutionException(Throwable cause) {
        super(cause);
    }

    public ExecutionException(String message, Throwable cause) {
        super(message, cause);
    }
}
