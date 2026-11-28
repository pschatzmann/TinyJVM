package java.util;

/**
 * Common superclass of the exceptions thrown for an invalid format string.
 */
public class IllegalFormatException extends IllegalArgumentException {
    public IllegalFormatException(String message) {
        super(message);
    }

    public IllegalFormatException() {
        super();
    }
}
