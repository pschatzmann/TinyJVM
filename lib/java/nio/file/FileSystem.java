package java.nio.file;

import java.nio.file.spi.FileSystemProvider;

// A file system (java.nio.file.FileSystem). TinyJVM has no file system behind this type.
public abstract class FileSystem {
    public abstract FileSystemProvider provider();

    public abstract boolean isOpen();

    public abstract void close() throws java.io.IOException;

    public abstract Path getPath(String first, String... more);
}
