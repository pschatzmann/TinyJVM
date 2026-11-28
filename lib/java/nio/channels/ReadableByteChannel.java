package java.nio.channels;

import java.io.IOException;
import java.nio.ByteBuffer;

// A channel that reads bytes (java.nio.channels.ReadableByteChannel).
public interface ReadableByteChannel extends Channel {
    int read(ByteBuffer dst) throws IOException;
}
