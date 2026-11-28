package java.nio.file;

// (java.nio.file.DirectoryNotEmptyException)
public class DirectoryNotEmptyException extends FileSystemException {
    public DirectoryNotEmptyException(String file) {
        super(file);
    }
}
