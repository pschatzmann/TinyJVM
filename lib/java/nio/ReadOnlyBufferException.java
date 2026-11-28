package java.nio;

// Thrown when a write is attempted on a read-only buffer.
public class ReadOnlyBufferException extends UnsupportedOperationException {
    public ReadOnlyBufferException() { }
}
