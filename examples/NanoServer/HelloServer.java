import fi.iki.elonen.NanoHTTPD;

// A small HTTP server built on NanoHTTPD (nanohttpd-2.3.1.jar, see dependencies.txt). setup() starts it; each request
// is handled on its own green thread, which the sketch's loop() gives time to (vm.pumpThreads()). The same program
// runs on the desktop (TJVM_DESKTOP) and on the ESP32.
public class HelloServer extends NanoHTTPD {
    private static final int PORT = 8080;
    private static HelloServer server;

    HelloServer(int port) {
        super(port);
    }

    @Override
    public Response serve(IHTTPSession session) {
        String body = "Hello from TinyJVM: " + session.getMethod() + " " + session.getUri() + "\n";
        return newFixedLengthResponse(Response.Status.OK, "text/plain", body);
    }

    public static void setup() throws Exception {
        server = new HelloServer(PORT);
        server.start();
        System.out.println("listening on port " + server.getListeningPort());
    }

    public static void loop() {
    }
}
