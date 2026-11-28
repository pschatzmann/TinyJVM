import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;

public class NetSocketTest {
    public static void main(String[] args) throws Exception {
        InetAddress loop = InetAddress.getByName("127.0.0.1");
        System.out.println(loop.getHostAddress() + " " + loop.getAddress().length);

        // Port 0: the kernel picks a free port, so parallel test variants do not collide.
        ServerSocket server = new ServerSocket(0);
        int port = server.getLocalPort();
        System.out.println(port > 0);

        // The connection is queued by the kernel until accept() is called.
        Socket client = new Socket("127.0.0.1", port);
        Socket peer = server.accept();

        OutputStream out = client.getOutputStream();
        out.write("hello, socket".getBytes("UTF-8"));
        out.flush();

        InputStream in = peer.getInputStream();
        byte[] buf = new byte[64];
        int n = in.read(buf, 0, buf.length);
        String got = new String(buf, 0, n, "UTF-8");
        System.out.println("server got: " + got);

        peer.getOutputStream().write(got.toUpperCase().getBytes("UTF-8"));
        int m = client.getInputStream().read(buf, 0, buf.length);
        System.out.println("client got: " + new String(buf, 0, m, "UTF-8"));

        client.close();
        System.out.println(client.isClosed() + " " + client.isConnected());
        peer.close();
        server.close();

        try {
            new Socket("127.0.0.1", 47812);
            System.out.println("unexpected connect");
        } catch (java.net.ConnectException e) {
            System.out.println("connection refused");
        }
        try {
            InetAddress.getByName("no-such-host.invalid");
            System.out.println("unexpected resolve");
        } catch (java.net.UnknownHostException e) {
            System.out.println("unknown host");
        }
    }
}
