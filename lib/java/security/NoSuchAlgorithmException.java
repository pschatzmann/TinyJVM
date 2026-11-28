package java.security;

/**
 * Thrown when the requested cryptographic algorithm is not available.
 */
public class NoSuchAlgorithmException extends GeneralSecurityException {
    public NoSuchAlgorithmException() { super(); }
    public NoSuchAlgorithmException(String message) { super(message); }
}
