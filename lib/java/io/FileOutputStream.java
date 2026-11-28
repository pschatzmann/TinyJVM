package java.io;

// Writes a file. The file is created or truncated, unless opened for appending.
/**
 * An output stream that writes bytes to a file.
 */
public class FileOutputStream extends OutputStream {
    private int handle = -1;

    public FileOutputStream(String name) throws FileNotFoundException {
        this(name, false);
    }

    public FileOutputStream(String name, boolean append) throws FileNotFoundException {
        if (name == null) throw new NullPointerException();
        handle = FileSystemNative.open(name, append ? FileSystemNative.APPEND : FileSystemNative.WRITE);
    }

    public FileOutputStream(File file) throws FileNotFoundException {
        this(file.getPath(), false);
    }

    public FileOutputStream(File file, boolean append) throws FileNotFoundException {
        this(file.getPath(), append);
    }

    private void checkOpen() throws IOException {
        if (handle < 0) throw new IOException("Stream Closed");
    }

    public void write(int b) throws IOException {
        write(new byte[] {(byte) b}, 0, 1);
    }

    public void write(byte[] b, int off, int len) throws IOException {
        checkOpen();
        FileSystemNative.write(handle, b, off, len);
    }

    public void close() throws IOException {
        if (handle >= 0) {
            FileSystemNative.close(handle);
            handle = -1;
        }
    }
}
