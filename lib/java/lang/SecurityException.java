package java.lang;

// A security manager refused an operation (java.lang.SecurityException).
/**
 * Thrown by a security manager to report a security violation.
 */
public class SecurityException extends RuntimeException {
    public SecurityException() {
    }

    public SecurityException(String message) {
        super(message);
    }

    public SecurityException(String message, Throwable cause) {
        super(message, cause);
    }

    public SecurityException(Throwable cause) {
        super(cause);
    }
}
