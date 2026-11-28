package java.security;

// A key store operation failed (java.security.KeyStoreException).
/**
 * Thrown when a key store cannot be accessed or used.
 */
public class KeyStoreException extends GeneralSecurityException {
    public KeyStoreException(String msg) {
        super(msg);
    }
}
