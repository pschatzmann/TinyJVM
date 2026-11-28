package java.util;

// A locale tag is malformed (java.util.IllformedLocaleException).
/**
 * Thrown when a language tag or locale is not well formed.
 */
public class IllformedLocaleException extends RuntimeException {
    public IllformedLocaleException() {
    }

    public IllformedLocaleException(String message) {
        super(message);
    }
}
