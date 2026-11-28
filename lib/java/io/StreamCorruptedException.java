package java.io;

/**
 * Thrown when the data in an object stream does not follow the serialization format.
 */
public class StreamCorruptedException extends IOException {
    public StreamCorruptedException() { super(); }
    public StreamCorruptedException(String message) { super(message); }
}
