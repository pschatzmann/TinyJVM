package java.util;

/**
 * Thrown when a format conversion does not match the type of its argument.
 */
public class IllegalFormatConversionException extends IllegalFormatException {
    public IllegalFormatConversionException(char c, Class<?> arg) {
        super(c + " != " + arg.getName());
    }
}
