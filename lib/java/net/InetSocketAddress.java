package java.net;

// A socket address: an IP address (or a host name not yet resolved) and a port (java.net.InetSocketAddress).
/**
 * An IP address and port number, for sockets.
 */
public class InetSocketAddress extends SocketAddress {
    private final String hostname;
    private final InetAddress addr;
    private final int port;

    // The wildcard address on the given port.
    public InetSocketAddress(int port) {
        this((InetAddress) null, port);
    }

    public InetSocketAddress(String hostname, int port) {
        this.hostname = hostname;
        this.addr = resolve(hostname);
        this.port = port;
    }

    public InetSocketAddress(InetAddress addr, int port) {
        this.hostname = addr == null ? null : addr.getHostName();
        this.addr = addr;
        this.port = port;
    }

    private static InetAddress resolve(String host) {
        if (host == null) return null;
        try {
            return InetAddress.getByName(host);
        } catch (UnknownHostException e) {
            return null;
        }
    }

    public static InetSocketAddress createUnresolved(String host, int port) {
        return new InetSocketAddress(host, port, true);
    }

    // An address whose host name is not resolved.
    private InetSocketAddress(String host, int port, boolean unresolved) {
        this.hostname = host;
        this.addr = null;
        this.port = port;
    }

    public String getHostName() { return hostname; }

    public String getHostString() { return hostname; }

    public int getPort() { return port; }

    public boolean isUnresolved() { return addr == null; }

    public InetAddress getAddress() { return addr; }

    // As the JDK: the address (host name and IP) and the port; an unresolved name is shown as such.
    public String toString() {
        if (addr != null) return addr.toString() + ":" + port;
        if (hostname == null) return "0.0.0.0/0.0.0.0:" + port;
        return hostname + "/<unresolved>:" + port;
    }
}
