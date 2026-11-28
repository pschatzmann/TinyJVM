package java.nio.channels;

import java.io.IOException;
import java.nio.ByteBuffer;

// A channel over a file (java.nio.channels.FileChannel). The writes go straight to the file, so force does
// nothing. Memory mapping and the transfers between channels are not provided.
public abstract class FileChannel implements SeekableByteChannel {
    protected FileChannel() {
    }

    // FileChannel.open is not provided: it would tie every program that uses a file channel to java.nio.file (and so to
    // java.time). Files.newByteChannel opens the same channels.

    public void force(boolean metaData) throws IOException {
    }

    public long transferTo(long position, long count, WritableByteChannel target) throws IOException {
        throw new UnsupportedOperationException("transferTo is not provided");
    }

    public long transferFrom(ReadableByteChannel src, long position, long count) throws IOException {
        throw new UnsupportedOperationException("transferFrom is not provided");
    }

    public abstract int read(ByteBuffer dst, long position) throws IOException;

    public abstract int write(ByteBuffer src, long position) throws IOException;
}
