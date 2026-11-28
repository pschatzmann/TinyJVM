package java.net;

import java.io.IOException;

// A TCP server socket.
/**
 * A socket that waits for connections from clients.
 */
public class ServerSocket {
    private int fd = -1;
    private boolean closed;
    // The address to bind to: null is the wildcard address.
    private String bindHost;
    private int backlog = 50;

    // An unbound socket; call bind() before accept().
    public ServerSocket() {
    }

    public ServerSocket(int port) throws IOException {
        bind(new InetSocketAddress(port));
    }

    // The number of connections queued for accept() (50 when not positive, as the JDK).
    public ServerSocket(int port, int backlog) throws IOException {
        this.backlog = backlog > 0 ? backlog : 50;
        bind(new InetSocketAddress(port));
    }

    // Listens on bindAddr (the wildcard address when null).
    public ServerSocket(int port, int backlog, InetAddress bindAddr) throws IOException {
        this.backlog = backlog > 0 ? backlog : 50;
        this.bindHost = bindAddr == null ? null : bindAddr.getHostAddress();
        bind(new InetSocketAddress(port));
    }

    // Binds to the address of endpoint (the wildcard address when it has none), on its port.
    public void bind(SocketAddress endpoint) throws IOException {
        if (closed) throw new SocketException("ServerSocket is closed");
        if (fd >= 0) throw new SocketException("Already bound");
        if (!(endpoint instanceof InetSocketAddress)) {
            throw new IllegalArgumentException("unsupported address type");
        }
        InetSocketAddress isa = (InetSocketAddress) endpoint;
        String host = isa.getAddress() != null ? isa.getAddress().getHostAddress() : bindHost;
        fd = NetworkSystem.listen(host, isa.getPort(), backlog);
    }

    public boolean isBound() {
        return fd >= 0;
    }

    public Socket accept() throws IOException {
        if (closed) throw new SocketException("ServerSocket is closed");
        if (fd < 0) throw new SocketException("Socket is not bound yet");
        NetworkSystem.awaitReady(fd);
        int client = NetworkSystem.accept(fd);
        return new Socket(client, "client", 0);
    }

    public int getLocalPort() throws IOException {
        if (fd < 0) return -1;
        return NetworkSystem.localPort(fd);
    }

    // The listening socket always sets SO_REUSEADDR; the option is kept for callers.
    private boolean reuseAddress = true;

    public void setReuseAddress(boolean on) throws SocketException {
        reuseAddress = on;
    }

    public boolean getReuseAddress() throws SocketException {
        return reuseAddress;
    }

    public boolean isClosed() { return closed; }

    public void close() throws IOException {
        if (!closed) {
            closed = true;
            if (fd >= 0) NetworkSystem.close(fd);
        }
    }

    public SocketAddress getLocalSocketAddress() {
        if (fd < 0) return null;
        try {
            return new InetSocketAddress(getInetAddress(), getLocalPort());
        } catch (IOException e) {
            return null;
        }
    }

    // The address the socket is bound to (0.0.0.0 for the wildcard address); null when not bound.
    public InetAddress getInetAddress() {
        if (fd < 0) return null;
        try {
            return InetAddress.getByName(NetworkSystem.localAddress(fd));
        } catch (IOException e) {
            return null;
        }
    }

    private int receiveBufferSize = 65536;

    public void setReceiveBufferSize(int size) throws SocketException {
        if (size <= 0) throw new IllegalArgumentException("invalid receive size");
        receiveBufferSize = size;
        if (fd < 0) return;
        try {
            NetworkSystem.setOption(fd, NetworkSystem.OPT_RCVBUF, size);
        } catch (IOException e) {
            throw new SocketException(e.getMessage());
        }
    }

    public int getReceiveBufferSize() throws SocketException {
        return receiveBufferSize;
    }
}
