package java.security;

// A key store operation failed (java.security.KeyStoreException).
public class KeyStoreException extends GeneralSecurityException {
    public KeyStoreException(String msg) {
        super(msg);
    }
}
