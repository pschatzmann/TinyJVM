package java.net;

import java.io.IOException;

/**
 * Thrown when the IP address of a host cannot be determined.
 */
public class UnknownHostException extends IOException {
    public UnknownHostException() { super(); }
    public UnknownHostException(String message) { super(message); }
}
