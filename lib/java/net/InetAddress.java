package java.net;

// IPv4 addresses. Names are resolved by the platform's resolver.
/**
 * An IP address, with methods to resolve host names.
 */
public class InetAddress {
    private final String host;
    private final String address;

    InetAddress(String host, String address) {
        this.host = host;
        this.address = address;
    }

    public static InetAddress getByName(String host) throws UnknownHostException {
        if (host == null || host.length() == 0) return getLoopbackAddress();
        String address = NetworkSystem.resolve(host);
        return new InetAddress(host, address);
    }

    // The device has no host name of its own: the local host is the loopback address.
    // The addresses of a host: the VM resolves a host to one address.
    public static InetAddress[] getAllByName(String host) throws UnknownHostException {
        return new InetAddress[] {getByName(host)};
    }

    public static InetAddress getLocalHost() throws UnknownHostException {
        return getLoopbackAddress();
    }

    public static InetAddress getLoopbackAddress() {
        return new InetAddress("localhost", "127.0.0.1");
    }

    public boolean isAnyLocalAddress() { return address.equals("0.0.0.0"); }

    public boolean isLoopbackAddress() { return address.startsWith("127."); }

    public String getHostName() { return host; }

    public String getHostAddress() { return address; }

    public byte[] getAddress() {
        byte[] result = new byte[4];
        int part = 0, index = 0, value = 0;
        for (int i = 0; i <= address.length(); i++) {
            char c = i < address.length() ? address.charAt(i) : '.';
            if (c == '.') {
                result[index++] = (byte) value;
                value = 0;
                part++;
            } else {
                value = value * 10 + (c - '0');
            }
        }
        return result;
    }

    // As the JDK: the host name, then the address. A literal address has no host name.
    public String toString() {
        return (host == null || host.equals(address) ? "" : host) + "/" + address;
    }

    public String getCanonicalHostName() {
        return getHostName();
    }

    public boolean isLinkLocalAddress() {
        return address.startsWith("169.254.");
    }
}
