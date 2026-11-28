package java.io;

/**
 * Thrown when a deserialized object fails validation.
 */
public class InvalidObjectException extends ObjectStreamException {
    public InvalidObjectException(String reason) { super(reason); }
}
