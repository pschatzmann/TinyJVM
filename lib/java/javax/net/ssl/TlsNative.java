package javax.net.ssl;

import java.io.IOException;

// Native TLS connections (TinyTLS on hosts that compile it in, see src/tinyjvm/Tls.h).
// Handles are returned by open() and passed to the other methods until close().
final class TlsNative {
    private TlsNative() {}

    // Whether TLS is compiled into this VM.
    static native boolean available();

    // Connects, runs the TLS handshake and returns a handle. Throws
    // java.net.ConnectException when the host cannot be reached, and
    // SSLHandshakeException when the handshake or certificate check fails.
    static native int open(String host, int port, int timeoutMs, boolean verify) throws IOException;

    // Writes all the bytes.
    static native int write(int handle, byte[] b, int off, int len) throws IOException;

    // Reads at least one byte, or returns -1 at the end of the stream.
    static native int read(int handle, byte[] b, int off, int len) throws IOException;

    static native int available(int handle) throws IOException;

    static native void close(int handle);
}
