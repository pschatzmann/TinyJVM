package java.io;

// A character conversion failed (java.io.CharConversionException).
/**
 * Thrown when a character conversion fails.
 */
public class CharConversionException extends java.io.IOException {
    public CharConversionException() {
    }

    public CharConversionException(String message) {
        super(message);
    }
}
