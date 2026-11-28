import java.io.IOException;
import java.net.ServerSocket;
import javax.net.ssl.SSLHandshakeException;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.SSLSocketFactory;

// TLS failures that do not need a server: a refused connection, and a handshake
// with a server that never answers.
public class TlsTest {
    public static void main(String[] args) throws Exception {
        SSLSocketFactory factory = SSLSocketFactory.getDefault();
        System.out.println(factory.getDefaultCipherSuites().length);

        ServerSocket probe = new ServerSocket(0);
        int closedPort = probe.getLocalPort();
        probe.close();
        try {
            factory.createSocket("127.0.0.1", closedPort).getInputStream();
        } catch (IOException e) {
            System.out.println("refused " + e.getClass().getSimpleName());
        }

        ServerSocket silent = new ServerSocket(0);
        SSLSocket socket = (SSLSocket) factory.createSocket("127.0.0.1", silent.getLocalPort());
        socket.setSoTimeout(1000);
        try {
            socket.startHandshake();
        } catch (SSLHandshakeException e) {
            System.out.println("handshake failed");
        }
        System.out.println(socket.isConnected());
        socket.close();
        silent.close();
    }
}
