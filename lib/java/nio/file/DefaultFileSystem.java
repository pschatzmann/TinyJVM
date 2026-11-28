package java.nio.file;

import java.nio.file.spi.FileSystemProvider;

// The default file system: paths over the file operations of java.io (FileSystems.getDefault).
final class DefaultFileSystem extends FileSystem {
    public FileSystemProvider provider() {
        throw new UnsupportedOperationException("java.nio.file: no file system provider");
    }

    public boolean isOpen() {
        return true;
    }

    public void close() {
        throw new UnsupportedOperationException("the default file system cannot be closed");
    }

    public Path getPath(String first, String... more) {
        StringBuilder sb = new StringBuilder(first);
        for (String part : more) {
            if (part.isEmpty()) continue;
            if (sb.length() > 0) sb.append('/');
            sb.append(part);
        }
        return new FsPath(sb.toString());
    }
}
