package java.nio.file;

import java.io.IOException;

// A file system operation failed (java.nio.file.FileSystemException).
public class FileSystemException extends IOException {
    private final String file;

    public FileSystemException(String file) {
        super(file);
        this.file = file;
    }

    public FileSystemException(String file, String other, String reason) {
        super(reason == null ? file : reason);
        this.file = file;
    }

    public String getFile() {
        return file;
    }
}
