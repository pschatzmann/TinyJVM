package java.io;

// A file with a movable position: reads and writes at any place, and the
// DataInput/DataOutput encodings (big-endian, as in the JDK). Modes: "r" (read),
// "rw" (read and write, created when missing). The length cannot be changed.
/**
 * A file that can be read and written at any position.
 */
public class RandomAccessFile implements DataOutput, DataInput, Closeable {
    private int handle = -1;

    public RandomAccessFile(String name, String mode) throws FileNotFoundException {
        if (name == null) throw new NullPointerException();
        int m;
        if (mode.equals("r")) m = FileSystemNative.READ;
        else if (mode.equals("rw") || mode.equals("rws") || mode.equals("rwd")) m = FileSystemNative.READ_WRITE;
        else throw new IllegalArgumentException("Illegal mode \"" + mode + "\" must be one of \"r\", \"rw\", \"rws\", or \"rwd\"");
        handle = FileSystemNative.open(name, m);
    }

    public RandomAccessFile(File file, String mode) throws FileNotFoundException {
        this(file.getPath(), mode);
    }

    private void checkOpen() throws IOException {
        if (handle < 0) throw new IOException("Stream Closed");
    }

    public int read() throws IOException {
        byte[] one = new byte[1];
        return read(one, 0, 1) < 0 ? -1 : one[0] & 0xFF;
    }

    public int read(byte[] b, int off, int len) throws IOException {
        checkOpen();
        if (len == 0) return 0;
        return FileSystemNative.read(handle, b, off, len);
    }

    public int read(byte[] b) throws IOException {
        return read(b, 0, b.length);
    }

    public void readFully(byte[] b, int off, int len) throws IOException {
        int done = 0;
        while (done < len) {
            int n = read(b, off + done, len - done);
            if (n < 0) throw new EOFException();
            done += n;
        }
    }

    public void readFully(byte[] b) throws IOException {
        readFully(b, 0, b.length);
    }

    public int skipBytes(int n) throws IOException {
        if (n <= 0) return 0;
        long pos = getFilePointer();
        long target = Math.min(length(), pos + n);
        seek(target);
        return (int) (target - pos);
    }

    public void write(int b) throws IOException {
        write(new byte[] {(byte) b}, 0, 1);
    }

    public void write(byte[] b) throws IOException {
        write(b, 0, b.length);
    }

    public void write(byte[] b, int off, int len) throws IOException {
        checkOpen();
        FileSystemNative.write(handle, b, off, len);
    }

    // The channel of this file (see java.nio.channels.RandomAccessFileChannel).
    public java.nio.channels.FileChannel getChannel() {
        return new java.nio.channels.RandomAccessFileChannel(this);
    }

    public long getFilePointer() throws IOException {
        checkOpen();
        return FileSystemNative.tell(handle);
    }

    public void seek(long pos) throws IOException {
        checkOpen();
        if (pos < 0) throw new IOException("Negative seek offset");
        FileSystemNative.seek(handle, pos);
    }

    public long length() throws IOException {
        checkOpen();
        return FileSystemNative.size(handle);
    }

    public void close() throws IOException {
        if (handle >= 0) {
            FileSystemNative.close(handle);
            handle = -1;
        }
    }

    // DataInput

    public boolean readBoolean() throws IOException {
        return readUnsignedByte() != 0;
    }

    public byte readByte() throws IOException {
        return (byte) readUnsignedByte();
    }

    public int readUnsignedByte() throws IOException {
        int b = read();
        if (b < 0) throw new EOFException();
        return b;
    }

    public short readShort() throws IOException {
        return (short) readUnsignedShort();
    }

    public int readUnsignedShort() throws IOException {
        return (readUnsignedByte() << 8) | readUnsignedByte();
    }

    public char readChar() throws IOException {
        return (char) readUnsignedShort();
    }

    public int readInt() throws IOException {
        return (readUnsignedShort() << 16) | readUnsignedShort();
    }

    public long readLong() throws IOException {
        return ((long) readInt() << 32) | (readInt() & 0xFFFFFFFFL);
    }

    public float readFloat() throws IOException {
        return Float.intBitsToFloat(readInt());
    }

    public double readDouble() throws IOException {
        return Double.longBitsToDouble(readLong());
    }

    public String readLine() throws IOException {
        StringBuilder sb = new StringBuilder();
        int c = read();
        if (c < 0) return null;
        while (c >= 0 && c != '\n') {
            if (c == '\r') {
                long pos = getFilePointer();
                if (read() != '\n') seek(pos);
                break;
            }
            sb.append((char) c);
            c = read();
        }
        return sb.toString();
    }

    public String readUTF() throws IOException {
        int length = readUnsignedShort();
        byte[] bytes = new byte[length];
        readFully(bytes);
        return new DataInputStream(new ByteArrayInputStream(withLength(bytes))).readUTF();
    }

    private static byte[] withLength(byte[] bytes) {
        byte[] out = new byte[bytes.length + 2];
        out[0] = (byte) (bytes.length >>> 8);
        out[1] = (byte) bytes.length;
        System.arraycopy(bytes, 0, out, 2, bytes.length);
        return out;
    }

    // DataOutput

    public void writeBoolean(boolean v) throws IOException {
        write(v ? 1 : 0);
    }

    public void writeByte(int v) throws IOException {
        write(v);
    }

    public void writeShort(int v) throws IOException {
        write(new byte[] {(byte) (v >>> 8), (byte) v}, 0, 2);
    }

    public void writeChar(int v) throws IOException {
        writeShort(v);
    }

    public void writeInt(int v) throws IOException {
        write(new byte[] {(byte) (v >>> 24), (byte) (v >>> 16), (byte) (v >>> 8), (byte) v}, 0, 4);
    }

    public void writeLong(long v) throws IOException {
        writeInt((int) (v >>> 32));
        writeInt((int) v);
    }

    public void writeFloat(float v) throws IOException {
        writeInt(Float.floatToIntBits(v));
    }

    public void writeDouble(double v) throws IOException {
        writeLong(Double.doubleToLongBits(v));
    }

    public void writeBytes(String s) throws IOException {
        for (int i = 0; i < s.length(); i++) write(s.charAt(i));
    }

    public void writeChars(String s) throws IOException {
        for (int i = 0; i < s.length(); i++) writeChar(s.charAt(i));
    }

    public void writeUTF(String str) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        new DataOutputStream(bytes).writeUTF(str);
        byte[] b = bytes.toByteArray();
        write(b, 0, b.length);
    }
}
