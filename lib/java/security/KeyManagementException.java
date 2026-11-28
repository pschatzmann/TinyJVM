package java.security;

// Key management failed (java.security.KeyManagementException).
/**
 * Thrown when a key management operation fails.
 */
public class KeyManagementException extends KeyException {
    public KeyManagementException() {
        super();
    }

    public KeyManagementException(String msg) {
        super(msg);
    }
}
