package java.net;

/**
 * Thrown when a socket cannot be bound to the requested address or port.
 */
public class BindException extends SocketException {
    public BindException() { super(); }
    public BindException(String message) { super(message); }
}
