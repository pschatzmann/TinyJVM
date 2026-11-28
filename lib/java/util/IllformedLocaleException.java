package java.util;

// A locale tag is malformed (java.util.IllformedLocaleException).
public class IllformedLocaleException extends RuntimeException {
    public IllformedLocaleException() {
    }

    public IllformedLocaleException(String message) {
        super(message);
    }
}
