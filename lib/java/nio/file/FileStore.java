package java.nio.file;

// The storage of a file system (java.nio.file.FileStore).
public abstract class FileStore {
    public abstract long getUsableSpace() throws java.io.IOException;

    public abstract long getTotalSpace() throws java.io.IOException;
}
