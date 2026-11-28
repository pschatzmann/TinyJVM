package java.lang;

/**
 * Thrown when a string cannot be converted to a number.
 */
public class NumberFormatException extends IllegalArgumentException {
    public NumberFormatException() { super(); }
    public NumberFormatException(String message) { super(message); }
}
