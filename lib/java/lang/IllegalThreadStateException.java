package java.lang;

/**
 * Thrown when a thread is not in the right state for the requested operation.
 */
public class IllegalThreadStateException extends IllegalArgumentException {
    public IllegalThreadStateException() { super(); }
    public IllegalThreadStateException(String message) { super(message); }
}
