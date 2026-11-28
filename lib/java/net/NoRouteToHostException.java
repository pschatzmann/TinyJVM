package java.net;

// No route to the host (java.net.NoRouteToHostException).
/**
 * Thrown when no route to the host can be found.
 */
public class NoRouteToHostException extends SocketException {
    public NoRouteToHostException(String msg) {
        super(msg);
    }
}
