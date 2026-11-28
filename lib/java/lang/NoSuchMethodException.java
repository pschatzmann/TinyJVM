package java.lang;

/**
 * Thrown when a method with the requested name and parameter types cannot be found.
 */
public class NoSuchMethodException extends ReflectiveOperationException {
    public NoSuchMethodException() { super(); }
    public NoSuchMethodException(String message) { super(message); }
}
