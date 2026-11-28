package java.util.concurrent;

// A task was not accepted by an executor, e.g. after shutdown (java.util.concurrent.RejectedExecutionException).
public class RejectedExecutionException extends RuntimeException {
    public RejectedExecutionException() {
    }

    public RejectedExecutionException(String message) {
        super(message);
    }
}
