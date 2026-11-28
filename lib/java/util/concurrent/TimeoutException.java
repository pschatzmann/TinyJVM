package java.util.concurrent;

// A wait for a result ran out of time (java.util.concurrent.TimeoutException).
public class TimeoutException extends Exception {
    public TimeoutException() {
    }

    public TimeoutException(String message) {
        super(message);
    }
}
