package java.nio.channels;

import java.io.IOException;

// A channel with a position (java.nio.channels.SeekableByteChannel).
public interface SeekableByteChannel extends ReadableByteChannel, WritableByteChannel {
    long position() throws IOException;

    SeekableByteChannel position(long newPosition) throws IOException;

    long size() throws IOException;

    SeekableByteChannel truncate(long size) throws IOException;
}
