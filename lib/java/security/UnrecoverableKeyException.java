package java.security;

// A key cannot be recovered (java.security.UnrecoverableKeyException).
/**
 * Thrown when a key cannot be recovered from a key store, for example with a wrong password.
 */
public class UnrecoverableKeyException extends GeneralSecurityException {
    public UnrecoverableKeyException(String msg) {
        super(msg);
    }
}
