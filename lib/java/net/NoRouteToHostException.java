package java.net;

// No route to the host (java.net.NoRouteToHostException).
public class NoRouteToHostException extends SocketException {
    public NoRouteToHostException(String msg) {
        super(msg);
    }
}
