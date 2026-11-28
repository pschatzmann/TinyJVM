package java.io;

// Wraps an IOException where a method cannot throw it (java.io.UncheckedIOException).
/**
 * A runtime exception that wraps an IOException, for use where checked exceptions cannot be thrown.
 */
public class UncheckedIOException extends RuntimeException {
    public UncheckedIOException(String message, IOException cause) {
        super(message, cause);
    }

    public UncheckedIOException(IOException cause) {
        super(cause);
    }

    @Override
    public IOException getCause() {
        return (IOException) super.getCause();
    }
}
