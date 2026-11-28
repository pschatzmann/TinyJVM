package java.nio.file;

import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.ByteBuffer;
import java.nio.channels.SeekableByteChannel;

// A seekable channel over a file (the channel of Files.newByteChannel), on a RandomAccessFile.
final class SeekableFileChannel extends java.nio.channels.FileChannel {
    private final RandomAccessFile file;
    private final boolean readable;
    private final boolean writable;
    private final boolean append;
    private boolean open = true;

    SeekableFileChannel(RandomAccessFile file, boolean readable, boolean writable, boolean append) {
        this.file = file;
        this.readable = readable;
        this.writable = writable;
        this.append = append;
    }

    public int read(ByteBuffer dst) throws IOException {
        check();
        if (!readable) throw new java.nio.channels.NonReadableChannelException();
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
        if (!writable) throw new java.nio.channels.NonWritableChannelException();
        if (append) file.seek(file.length());
        int n = src.remaining();
        byte[] buf = new byte[n];
        src.get(buf);
        file.write(buf, 0, n);
        return n;
    }

    public long position() throws IOException {
        check();
        return file.getFilePointer();
    }

    public SeekableByteChannel position(long newPosition) throws IOException {
        check();
        if (newPosition < 0) throw new IllegalArgumentException("negative position");
        file.seek(newPosition);
        return this;
    }

    public long size() throws IOException {
        check();
        return file.length();
    }

    public SeekableByteChannel truncate(long size) throws IOException {
        check();
        throw new UnsupportedOperationException("truncate: the file API has no truncate");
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
        if (!open) throw new java.nio.channels.ClosedChannelException();
    }
}
