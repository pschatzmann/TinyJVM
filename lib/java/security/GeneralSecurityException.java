package java.security;

/**
 * Common superclass of the security exceptions that are checked.
 */
public class GeneralSecurityException extends Exception {
    public GeneralSecurityException() { super(); }
    public GeneralSecurityException(String message) { super(message); }
}
