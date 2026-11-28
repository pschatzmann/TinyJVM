package java.security;

// A key is not valid (java.security.KeyException).
public class KeyException extends GeneralSecurityException {
    public KeyException() {
    }

    public KeyException(String message) {
        super(message);
    }
}
