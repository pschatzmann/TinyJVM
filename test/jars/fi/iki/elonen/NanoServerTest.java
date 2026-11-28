package fi.iki.elonen;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.Socket;

// Starts NanoHTTPD's server on an ephemeral port and talks to it over a real socket. The
// server thread and this thread are green threads of the same VM.
public class NanoServerTest {
    static class Greeter extends NanoHTTPD {
        Greeter() {
            super(0);
        }

        @Override
        public Response serve(IHTTPSession session) {
            String body = "hello " + session.getUri() + " " + session.getMethod();
            return newFixedLengthResponse(Response.Status.OK, "text/plain", body);
        }
    }

    public static void main(String[] args) throws Exception {
        Greeter server = new Greeter();
        server.start();
        int port = server.getListeningPort();

        Socket socket = new Socket("127.0.0.1", port);
        OutputStream out = socket.getOutputStream();
        out.write("GET /greet?x=1 HTTP/1.1\r\nHost: localhost\r\nConnection: close\r\n\r\n".getBytes("US-ASCII"));
        out.flush();
        InputStream in = socket.getInputStream();
        ByteArrayOutputStream response = new ByteArrayOutputStream();
        byte[] chunk = new byte[256];
        int n;
        while ((n = in.read(chunk, 0, chunk.length)) >= 0) {
            response.write(chunk, 0, n);
        }
        socket.close();

        String[] lines = response.toString("US-ASCII").split("\r\n");
        System.out.println(lines[0]);
        for (String line : lines) {
            if (line.startsWith("Content-Type") || line.startsWith("Content-Length")) {
                System.out.println(line);
            }
        }
        System.out.println(lines[lines.length - 1]);
        server.stop();
    }
}
