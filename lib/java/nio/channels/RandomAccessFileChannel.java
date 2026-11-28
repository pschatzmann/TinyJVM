package java.nio.channels;

import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.ByteBuffer;

// The channel of a RandomAccessFile (RandomAccessFile.getChannel): it reads and writes the file through it.
public final class RandomAccessFileChannel extends FileChannel {
    private final RandomAccessFile file;
    private boolean open = true;

    public RandomAccessFileChannel(RandomAccessFile file) {
        this.file = file;
    }

    public int read(ByteBuffer dst) throws IOException {
        check();
        int n = dst.remaining();
        if (n == 0) return 0;
        byte[] buf = new byte[n];
        int got = file.read(buf, 0, n);
        if (got < 0) return -1;
        dst.put(buf, 0, got);
        return got;
    }

    public int write(ByteBuffer src) throws IOException {
        check();
        int n = src.remaining();
        byte[] buf = new byte[n];
        src.get(buf);
        file.write(buf, 0, n);
        return n;
    }

    public int read(ByteBuffer dst, long position) throws IOException {
        long saved = position();
        position(position);
        try {
            return read(dst);
        } finally {
            position(saved);
        }
    }

    public int write(ByteBuffer src, long position) throws IOException {
        long saved = position();
        position(position);
        try {
            return write(src);
        } finally {
            position(saved);
        }
    }

    public long position() throws IOException {
        check();
        return file.getFilePointer();
    }

    public SeekableByteChannel position(long newPosition) throws IOException {
        check();
        file.seek(newPosition);
        return this;
    }

    public long size() throws IOException {
        check();
        return file.length();
    }

    public SeekableByteChannel truncate(long size) throws IOException {
        throw new UnsupportedOperationException("truncate is not provided");
    }

    public boolean isOpen() {
        return open;
    }

    public void close() throws IOException {
        if (open) {
            open = false;
            file.close();
        }
    }

    private void check() throws IOException {
        if (!open) throw new ClosedChannelException();
    }
}
