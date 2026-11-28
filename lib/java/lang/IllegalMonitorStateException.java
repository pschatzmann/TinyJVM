package java.lang;

/**
 * Thrown when a thread tries to wait on or notify a monitor it does not own.
 */
public class IllegalMonitorStateException extends RuntimeException {
    public IllegalMonitorStateException() { super(); }
    public IllegalMonitorStateException(String message) { super(message); }
}
