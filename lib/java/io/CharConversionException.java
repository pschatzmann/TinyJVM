package java.io;

// A character conversion failed (java.io.CharConversionException).
public class CharConversionException extends java.io.IOException {
    public CharConversionException() {
    }

    public CharConversionException(String message) {
        super(message);
    }
}
