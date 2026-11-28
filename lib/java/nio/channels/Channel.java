package java.nio.channels;

import java.io.Closeable;

// A channel that can be open or closed (java.nio.channels.Channel).
public interface Channel extends Closeable {
    boolean isOpen();

    void close() throws java.io.IOException;
}
