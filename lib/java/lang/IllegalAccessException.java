package java.lang;

/**
 * Thrown when the application has no access to the class, field, method or constructor it names.
 */
public class IllegalAccessException extends ReflectiveOperationException {
    public IllegalAccessException() { super(); }
    public IllegalAccessException(String message) { super(message); }
}
