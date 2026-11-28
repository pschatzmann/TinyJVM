package java.security;

// A key is not valid (java.security.KeyException).
/**
 * Common superclass of the exceptions about keys.
 */
public class KeyException extends GeneralSecurityException {
    public KeyException() {
    }

    public KeyException(String message) {
        super(message);
    }
}
