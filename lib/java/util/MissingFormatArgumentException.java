package java.util;

/**
 * Thrown when a format specifier has no matching argument.
 */
public class MissingFormatArgumentException extends IllegalFormatException {
    public MissingFormatArgumentException(String s) {
        super(s);
    }
}
