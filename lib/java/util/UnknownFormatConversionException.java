package java.util;

/**
 * Thrown when a format string contains an unknown conversion.
 */
public class UnknownFormatConversionException extends IllegalFormatException {
    public UnknownFormatConversionException(String s) {
        super("Conversion = '" + s + "'");
    }
}
