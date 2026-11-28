package java.security;

// A key cannot be recovered (java.security.UnrecoverableKeyException).
public class UnrecoverableKeyException extends GeneralSecurityException {
    public UnrecoverableKeyException(String msg) {
        super(msg);
    }
}
