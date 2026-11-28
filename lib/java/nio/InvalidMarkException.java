package java.nio;

// Thrown when reset() is called without a valid mark.
public class InvalidMarkException extends IllegalStateException {
    public InvalidMarkException() { }
}
