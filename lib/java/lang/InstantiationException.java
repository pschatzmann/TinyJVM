package java.lang;

/**
 * Thrown when an application tries to create an instance of an abstract class or interface.
 */
public class InstantiationException extends ReflectiveOperationException {
    public InstantiationException() { super(); }
    public InstantiationException(String message) { super(message); }
}
