package java.io;

// Native file operations (see src/tinyjvm/Builtins.h). Handles are returned by open()
// and used until close(). Paths are absolute or relative to the filesystem root.
final class FileSystemNative {
    static final int READ = 0;
    static final int WRITE = 1;
    static final int APPEND = 2;
    static final int READ_WRITE = 3;

    private FileSystemNative() {}

    static native boolean available();

    static native boolean exists(String path);

    static native boolean isDirectory(String path);

    static native long length(String path);

    static native long lastModified(String path);

    static native boolean setLastModified(String path, long time);

    static native boolean delete(String path);

    static native boolean mkdir(String path);

    static native boolean rename(String from, String to);

    static native String[] list(String path);

    static native int open(String path, int mode) throws FileNotFoundException;

    static native int read(int handle, byte[] b, int off, int len) throws IOException;

    static native void write(int handle, byte[] b, int off, int len) throws IOException;

    static native void seek(int handle, long position) throws IOException;

    static native long tell(int handle) throws IOException;

    static native long size(int handle) throws IOException;

    static native void close(int handle);
}
