package java.nio.file;

// (java.nio.file.AccessDeniedException)
public class AccessDeniedException extends FileSystemException {
    public AccessDeniedException(String file) {
        super(file);
    }
}
