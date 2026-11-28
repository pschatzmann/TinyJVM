package java.lang;

/**
 * Common superclass of the exceptions thrown by reflective operations, such as class lookup and member access.
 */
public class ReflectiveOperationException extends Exception {
    public ReflectiveOperationException() { super(); }
    public ReflectiveOperationException(String message) { super(message); }
}
