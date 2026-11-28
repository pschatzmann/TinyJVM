package java.lang;

/**
 * Thrown when an assertion fails.
 */
public class AssertionError extends Error {
    public AssertionError() { super(); }
    public AssertionError(Object detailMessage) { super(String.valueOf(detailMessage)); }
    public AssertionError(String message, Throwable cause) { super(message, cause); }
}
