package java.nio.file;

// (java.nio.file.FileAlreadyExistsException)
public class FileAlreadyExistsException extends FileSystemException {
    public FileAlreadyExistsException(String file) {
        super(file);
    }
}
