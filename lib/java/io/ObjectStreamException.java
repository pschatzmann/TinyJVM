package java.io;

/**
 * Base class of the exceptions thrown during object serialization.
 */
public abstract class ObjectStreamException extends IOException {
    protected ObjectStreamException() { super(); }
    protected ObjectStreamException(String message) { super(message); }
}
