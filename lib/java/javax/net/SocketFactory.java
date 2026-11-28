package javax.net;

import java.io.IOException;
import java.net.InetAddress;
import java.net.Socket;

// Creates client sockets (javax.net.SocketFactory). The default factory creates plain sockets.
public abstract class SocketFactory {
    private static SocketFactory defaultFactory;

    protected SocketFactory() {
    }

    public static synchronized SocketFactory getDefault() {
        if (defaultFactory == null) {
            defaultFactory = new DefaultSocketFactory();
        }
        return defaultFactory;
    }

    public abstract Socket createSocket() throws IOException;

    public abstract Socket createSocket(String host, int port) throws IOException;

    public abstract Socket createSocket(InetAddress host, int port) throws IOException;

    static class DefaultSocketFactory extends SocketFactory {
        public Socket createSocket() throws IOException {
            return new Socket();
        }

        public Socket createSocket(String host, int port) throws IOException {
            return new Socket(host, port);
        }

        public Socket createSocket(InetAddress host, int port) throws IOException {
            return new Socket(host.getHostAddress(), port);
        }
    }
}
