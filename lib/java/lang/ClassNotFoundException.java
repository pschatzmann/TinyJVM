package java.lang;

/**
 * Thrown when a class with the requested name cannot be found.
 */
public class ClassNotFoundException extends Exception {
    public ClassNotFoundException() { super(); }
    public ClassNotFoundException(String message) { super(message); }
}
