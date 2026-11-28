package java.net;

import java.io.IOException;

/**
 * Signals that an error occurred in a socket operation.
 */
public class SocketException extends IOException {
    public SocketException() { super(); }
    public SocketException(String message) { super(message); }
}
