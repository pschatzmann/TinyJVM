package java.security;

// A checked exception thrown by a privileged action (java.security.PrivilegedActionException).
/**
 * Wraps the checked exception thrown by a privileged action.
 */
public class PrivilegedActionException extends Exception {
    public PrivilegedActionException(Exception exception) {
        super(exception);
    }

    public Exception getException() {
        return (Exception) getCause();
    }
}
