package java.lang;

/**
 * Thrown when a field with the requested name cannot be found.
 */
public class NoSuchFieldException extends ReflectiveOperationException {
    public NoSuchFieldException() { super(); }
    public NoSuchFieldException(String message) { super(message); }
}
