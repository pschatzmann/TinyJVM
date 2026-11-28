package java.net;

/**
 * Thrown when a connection to a remote host is refused or fails.
 */
public class ConnectException extends SocketException {
    public ConnectException() { super(); }
    public ConnectException(String message) { super(message); }
}
