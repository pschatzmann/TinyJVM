package java.io;

// Reads a file from its beginning.
/**
 * An input stream that reads bytes from a file.
 */
public class FileInputStream extends InputStream {
    private int handle = -1;

    public FileInputStream(String name) throws FileNotFoundException {
        if (name == null) throw new NullPointerException();
        handle = FileSystemNative.open(name, FileSystemNative.READ);
    }

    public FileInputStream(File file) throws FileNotFoundException {
        this(file.getPath());
    }

    private void checkOpen() throws IOException {
        if (handle < 0) throw new IOException("Stream Closed");
    }

    public int read() throws IOException {
        byte[] one = new byte[1];
        int n = read(one, 0, 1);
        return n < 0 ? -1 : one[0] & 0xFF;
    }

    public int read(byte[] b, int off, int len) throws IOException {
        checkOpen();
        if (len == 0) return 0;
        return FileSystemNative.read(handle, b, off, len);
    }

    public long skip(long n) throws IOException {
        checkOpen();
        long pos = FileSystemNative.tell(handle);
        long target = Math.max(0L, Math.min(FileSystemNative.size(handle), pos + n));
        FileSystemNative.seek(handle, target);
        return target - pos;
    }

    public int available() throws IOException {
        checkOpen();
        long left = FileSystemNative.size(handle) - FileSystemNative.tell(handle);
        return (int) Math.max(0L, Math.min(Integer.MAX_VALUE, left));
    }

    public void close() throws IOException {
        if (handle >= 0) {
            FileSystemNative.close(handle);
            handle = -1;
        }
    }
}
