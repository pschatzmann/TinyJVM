package java.util.concurrent;

// A task was cancelled before its result was taken (java.util.concurrent.CancellationException).
/**
 * Thrown when a task is cancelled before it produces a result.
 */
public class CancellationException extends IllegalStateException {
    public CancellationException() {
    }

    public CancellationException(String message) {
        super(message);
    }
}
