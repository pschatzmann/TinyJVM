package java.io;

/**
 * Thrown when a file cannot be opened.
 */
public class FileNotFoundException extends IOException {
    public FileNotFoundException() { super(); }
    public FileNotFoundException(String s) { super(s); }
}
