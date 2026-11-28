package java.nio.file;

// The default file system (java.nio.file.FileSystems).
public final class FileSystems {
    private static final FileSystem DEFAULT = new DefaultFileSystem();

    private FileSystems() {
    }

    public static FileSystem getDefault() {
        return DEFAULT;
    }
}
