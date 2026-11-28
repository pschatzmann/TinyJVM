package java.security;

// A key cannot be used (java.security.InvalidKeyException).
/**
 * Thrown when a key is invalid for the operation.
 */
public class InvalidKeyException extends KeyException {
    public InvalidKeyException() {
    }

    public InvalidKeyException(String message) {
        super(message);
    }
}
