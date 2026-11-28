package java.nio.file;

// A file system could not be found (java.nio.file.FileSystemNotFoundException).
public class FileSystemNotFoundException extends RuntimeException {
    public FileSystemNotFoundException() {
    }

    public FileSystemNotFoundException(String message) {
        super(message);
    }
}
