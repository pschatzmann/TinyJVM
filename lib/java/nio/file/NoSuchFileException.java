package java.nio.file;

// (java.nio.file.NoSuchFileException)
public class NoSuchFileException extends FileSystemException {
    public NoSuchFileException(String file) {
        super(file);
    }
}
