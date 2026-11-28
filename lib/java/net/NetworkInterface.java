package java.net;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;

// Network interfaces (java.net.NetworkInterface). The VM has no network stack of its own, so there are no
// interfaces: enumerations are empty and lookups find nothing.
/**
 * A network interface of the host. On a device there are none, so the lists are empty.
 */
public final class NetworkInterface {
    private NetworkInterface() {
    }

    public static Enumeration<NetworkInterface> getNetworkInterfaces() throws SocketException {
        return Collections.enumeration(new ArrayList<NetworkInterface>());
    }

    public static NetworkInterface getByInetAddress(InetAddress addr) throws SocketException {
        return null;
    }

    public static NetworkInterface getByName(String name) throws SocketException {
        return null;
    }

    public Enumeration<InetAddress> getInetAddresses() {
        return Collections.enumeration(new ArrayList<InetAddress>());
    }

    public byte[] getHardwareAddress() throws SocketException {
        return null;
    }

    public String getName() {
        return null;
    }

    public boolean isUp() throws SocketException {
        return false;
    }

    public boolean isLoopback() throws SocketException {
        return false;
    }
}
