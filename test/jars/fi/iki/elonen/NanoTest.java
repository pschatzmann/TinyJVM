package fi.iki.elonen;


import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

// Runs NanoHTTPD's request handling on the calling thread: the request is read
// from a byte array and the response is written to another, so no server thread
// or socket is needed.
public class NanoTest {
    static class Greeter extends NanoHTTPD {
        Greeter(int port) {
            super(port);
        }

        @Override
        public Response serve(IHTTPSession session) {
            String body = "hello " + session.getUri() + " " + session.getMethod();
            return newFixedLengthResponse(Response.Status.OK, "text/plain", body);
        }
    }

    static String exchange(Greeter server, String request) throws IOException {
        ByteArrayInputStream in = new ByteArrayInputStream(request.getBytes("US-ASCII"));
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        NanoHTTPD.TempFileManager files = new NanoHTTPD.TempFileManager() {
            public NanoHTTPD.TempFile createTempFile(String hint) throws Exception {
                throw new IOException("no temporary files");
            }

            public void clear() {
            }
        };
        NanoHTTPD.HTTPSession session = server.new HTTPSession(files, in, out);
        try {
            session.execute();
        } catch (java.net.SocketException expected) {
            // After the response, the keep-alive loop reads end of input and reports
            // "NanoHttpd Shutdown", which a connection handler treats as normal.
        }
        return out.toString("US-ASCII");
    }

    public static void main(String[] args) throws Exception {
        Greeter server = new Greeter(8080);
        String response = exchange(server, "GET /greet?x=1 HTTP/1.1\r\nHost: localhost\r\nConnection: close\r\n\r\n");
        String[] lines = response.split("\r\n");
        System.out.println(lines[0]);
        for (String line : lines) {
            if (line.startsWith("Content-Type") || line.startsWith("Content-Length")) {
                System.out.println(line);
            }
        }
        System.out.println(lines[lines.length - 1]);
        System.out.println(exchange(server, "POST /echo HTTP/1.1\r\nHost: x\r\nContent-Length: 0\r\n\r\n").split("\r\n")[0]);
    }
}
