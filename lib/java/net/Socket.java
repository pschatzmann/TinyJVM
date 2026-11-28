package java.net;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

// A TCP client socket.
/**
 * A TCP client socket that connects to a server.
 */
public class Socket {
    private int fd = -1;
    private final String host;
    private final int port;
    private String remoteHost;
    private int remotePort;
    private boolean closed;
    private boolean connected;
    private InetAddress address;
    private InputStream input;
    private OutputStream output;
    private int soTimeout;

    // An unconnected socket (subclasses such as SSLSocket connect in their own way).
    public Socket() {
        this.host = null;
        this.port = 0;
    }

    public Socket(String host, int port) throws IOException {
        this.host = host;
        this.port = port;
        this.fd = NetworkSystem.connect(host, port);
        this.address = InetAddress.getByName(host);
        this.connected = true;
        applyAll();
    }

    Socket(int fd, String host, int port) throws IOException {
        this.fd = fd;
        this.host = host;
        this.port = port;
        this.connected = true;
        applyAll();
        String ip = NetworkSystem.peerAddress(fd);
        this.address = new InetAddress(ip, ip);
    }

    public InputStream getInputStream() throws IOException {
        checkOpen();
        if (input == null) {
            input = new InputStream() {
                public int read() throws IOException {
                    byte[] one = new byte[1];
                    int n = read(one, 0, 1);
                    return n < 0 ? -1 : (one[0] & 0xFF);
                }

                public int read(byte[] b, int off, int len) throws IOException {
                    checkOpen();
                    NetworkSystem.awaitReady(fd, soTimeout);
                    return NetworkSystem.read(fd, b, off, len);
                }
            };
        }
        return input;
    }

    public OutputStream getOutputStream() throws IOException {
        checkOpen();
        if (output == null) {
            output = new OutputStream() {
                public void write(int b) throws IOException {
                    write(new byte[] {(byte) b}, 0, 1);
                }

                public void write(byte[] b, int off, int len) throws IOException {
                    checkOpen();
                    NetworkSystem.write(fd, b, off, len);
                }
            };
        }
        return output;
    }

    // The peer address; null for sockets returned by ServerSocket.accept().
    // The read timeout in milliseconds (0: none). Reads that wait longer throw
    // SocketTimeoutException.
    public void setSoTimeout(int timeout) throws SocketException {
        if (timeout < 0) throw new IllegalArgumentException("timeout < 0");
        soTimeout = timeout;
    }

    public int getSoTimeout() throws SocketException {
        return soTimeout;
    }

    public InetAddress getInetAddress() { return address; }

    public int getPort() { return remoteHost != null ? remotePort : port; }

    // Like the JDK: stays true after close(); only a connection attempt sets it.
    public boolean isConnected() { return connected; }

    public boolean isClosed() { return closed; }

    public void close() throws IOException {
        if (!closed) {
            closed = true;
            NetworkSystem.close(fd);
        }
    }

    private void checkOpen() throws IOException {
        if (closed) throw new SocketException("Socket is closed");
    }

    public SocketAddress getRemoteSocketAddress() {
        if (!connected) return null;
        return new InetSocketAddress(address == null ? null : address.getHostAddress(), getPort());
    }

    // The address this end of the connection is bound to.
    public InetAddress getLocalAddress() {
        if (fd < 0) return null;
        try {
            return InetAddress.getByName(NetworkSystem.localAddress(fd));
        } catch (IOException e) {
            return null;
        }
    }

    public int getLocalPort() {
        if (fd < 0) return -1;
        try {
            return NetworkSystem.localPort(fd);
        } catch (IOException e) {
            return -1;
        }
    }

    public SocketAddress getLocalSocketAddress() {
        int port = getLocalPort();
        if (port < 0) return null;
        return new InetSocketAddress(getLocalAddress(), port);
    }

    // The options are stored, and applied to the socket where the network backend supports them.
    private boolean reuseAddress;
    private boolean lingerOn;
    private int linger = -1;
    private boolean inputShut;
    private boolean outputShut;

    public void setReuseAddress(boolean on) throws SocketException {
        reuseAddress = on;
        apply(NetworkSystem.OPT_REUSEADDR, on ? 1 : 0);
    }

    public boolean getReuseAddress() throws SocketException {
        return reuseAddress;
    }

    public void setSoLinger(boolean on, int linger) throws SocketException {
        lingerOn = on;
        this.linger = on ? linger : -1;
        apply(NetworkSystem.OPT_LINGER, this.linger);
    }

    public int getSoLinger() throws SocketException {
        return lingerOn ? linger : -1;
    }

    public void shutdownInput() throws IOException {
        checkOpen();
        inputShut = true;
    }

    public void shutdownOutput() throws IOException {
        checkOpen();
        outputShut = true;
    }

    public boolean isInputShutdown() {
        return inputShut;
    }

    public boolean isOutputShutdown() {
        return outputShut;
    }

    private boolean tcpNoDelay;
    private boolean keepAlive;
    private int receiveBufferSize = 65536;
    private int sendBufferSize = 65536;

    public void bind(SocketAddress bindpoint) throws IOException {
        checkOpen();
    }

    public void setTcpNoDelay(boolean on) throws SocketException {
        tcpNoDelay = on;
        apply(NetworkSystem.OPT_NODELAY, on ? 1 : 0);
    }

    public boolean getTcpNoDelay() throws SocketException {
        return tcpNoDelay;
    }

    public void setKeepAlive(boolean on) throws SocketException {
        keepAlive = on;
        apply(NetworkSystem.OPT_KEEPALIVE, on ? 1 : 0);
    }

    public boolean getKeepAlive() throws SocketException {
        return keepAlive;
    }

    public void setReceiveBufferSize(int size) throws SocketException {
        if (size <= 0) throw new IllegalArgumentException("invalid receive size");
        receiveBufferSize = size;
        apply(NetworkSystem.OPT_RCVBUF, size);
    }

    public int getReceiveBufferSize() throws SocketException {
        return receiveBufferSize;
    }

    public void setSendBufferSize(int size) throws SocketException {
        if (size <= 0) throw new IllegalArgumentException("invalid send size");
        sendBufferSize = size;
        apply(NetworkSystem.OPT_SNDBUF, size);
    }

    // Applies an option to the connected socket, where the backend supports it.
    private void apply(int option, int value) throws SocketException {
        if (fd < 0) return;
        try {
            NetworkSystem.setOption(fd, option, value);
        } catch (IOException e) {
            throw new SocketException(e.getMessage());
        }
    }

    // The options set before the connection are applied to it.
    private void applyAll() throws SocketException {
        apply(NetworkSystem.OPT_NODELAY, tcpNoDelay ? 1 : 0);
        apply(NetworkSystem.OPT_KEEPALIVE, keepAlive ? 1 : 0);
        apply(NetworkSystem.OPT_RCVBUF, receiveBufferSize);
        apply(NetworkSystem.OPT_SNDBUF, sendBufferSize);
        apply(NetworkSystem.OPT_LINGER, lingerOn ? linger : -1);
        apply(NetworkSystem.OPT_REUSEADDR, reuseAddress ? 1 : 0);
    }

    public int getSendBufferSize() throws SocketException {
        return sendBufferSize;
    }

    // Connects to an InetSocketAddress with a host name; the timeout is not applied to the connect.
    public void connect(SocketAddress endpoint) throws IOException {
        connect(endpoint, 0);
    }

    public void connect(SocketAddress endpoint, int timeout) throws IOException {
        checkOpen();
        if (endpoint == null) throw new IllegalArgumentException("connect: The address can't be null");
        if (timeout < 0) throw new IllegalArgumentException("connect: timeout can't be negative");
        if (connected) throw new SocketException("already connected");
        if (!(endpoint instanceof InetSocketAddress)) {
            throw new IllegalArgumentException("Unsupported address type");
        }
        InetSocketAddress address = (InetSocketAddress) endpoint;
        String name = address.getHostName();
        if (name == null) throw new UnknownHostException("unresolved address");
        this.fd = NetworkSystem.connect(name, address.getPort());
        this.remoteHost = name;
        this.remotePort = address.getPort();
        this.address = InetAddress.getByName(name);
        this.connected = true;
        applyAll();
    }
}
