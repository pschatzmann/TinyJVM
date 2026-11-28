package java.net;

import java.io.IOException;

// Native socket primitives (BSD sockets). The VM binds these methods; see
// src/tinyjvm/Builtins.h. Errors are reported as IOException subclasses.
/**
 * Native network operations (name resolution, connect, listen, read, write) used by the socket classes.
 */
public final class NetworkSystem {
    private NetworkSystem() {}

    static native String resolve(String host) throws UnknownHostException;

    static native int connect(String host, int port) throws IOException;

    // Listens on host (an IPv4 address; null or 0.0.0.0 is the wildcard address) and port.
    // Listens on host (an IPv4 address; null or 0.0.0.0 is the wildcard address), with a queue of backlog connections.
    static native int listen(String host, int port, int backlog) throws IOException;

    // Socket options (the values of NetBackend.h's kOpt... constants). A backend that does not apply an option ignores it.
    static final int OPT_NODELAY = 1;
    static final int OPT_KEEPALIVE = 2;
    static final int OPT_RCVBUF = 3;
    static final int OPT_SNDBUF = 4;
    static final int OPT_LINGER = 5;
    static final int OPT_REUSEADDR = 6;

    static native void setOption(int handle, int option, int value) throws IOException;

    static native int localPort(int fd) throws IOException;

    // The IPv4 address the socket is bound to, in dotted form.
    static native String localAddress(int fd) throws IOException;

    static native int accept(int fd) throws IOException;

    static native int read(int fd, byte[] buffer, int offset, int length) throws IOException;

    static native void write(int fd, byte[] buffer, int offset, int length) throws IOException;

    static native void close(int fd);

    // The IPv4 address of the peer of a connected socket.
    static native String peerAddress(int fd) throws IOException;

    // Whether accept() or read() on fd would not wait (see Builtins.h netReady).
    static native boolean ready(int fd);

    // Waits until fd is ready. The other green threads run meanwhile, so a server thread and
    // a client thread in the same VM do not block each other.
    static void awaitReady(int fd) throws IOException {
        awaitReady(fd, 0);
    }

    // As above, but gives up with SocketTimeoutException after timeoutMillis (0: no limit).
    static void awaitReady(int fd, int timeoutMillis) throws IOException {
        long deadline = timeoutMillis > 0 ? System.currentTimeMillis() + timeoutMillis : 0;
        while (!ready(fd)) {
            if (deadline != 0 && System.currentTimeMillis() >= deadline) {
                throw new SocketTimeoutException("Read timed out");
            }
            try {
                Thread.sleep(1);
            } catch (InterruptedException e) {
                throw new SocketException("interrupted");
            }
        }
    }
}
