package java.security;

// A key cannot be used (java.security.InvalidKeyException).
public class InvalidKeyException extends KeyException {
    public InvalidKeyException() {
    }

    public InvalidKeyException(String message) {
        super(message);
    }
}
