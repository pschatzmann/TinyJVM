import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;

// Socket options and the listen backlog: the values read back, the options applied to the sockets, and a connection
// made before accept() (it waits in the backlog).
public class SocketOptionsTest {
    public static void main(String[] args) throws Exception {
        ServerSocket server = new ServerSocket(0, 10, InetAddress.getByName("127.0.0.1"));
        server.setReceiveBufferSize(65536);
        int port = server.getLocalPort();
        System.out.println("bound " + server.getInetAddress().getHostAddress() + " port set " + (port > 0));

        Socket client = new Socket("127.0.0.1", port);
        client.setTcpNoDelay(true);
        client.setKeepAlive(true);
        client.setSoLinger(true, 5);
        client.setReuseAddress(true);
        client.setReceiveBufferSize(32768);
        client.setSendBufferSize(32768);
        System.out.println("nodelay " + client.getTcpNoDelay() + " keepalive " + client.getKeepAlive()
                + " linger " + client.getSoLinger() + " reuse " + client.getReuseAddress());

        OutputStream out = client.getOutputStream();
        out.write("ping".getBytes("US-ASCII"));
        out.flush();

        Socket accepted = server.accept();
        InputStream in = accepted.getInputStream();
        byte[] buf = new byte[4];
        int n = in.read(buf);
        System.out.println("read " + n + " " + new String(buf, 0, n, "US-ASCII"));
        System.out.println("peer " + accepted.getInetAddress().getHostAddress());

        accepted.close();
        client.close();
        server.close();
        System.out.println("done");
    }
}
