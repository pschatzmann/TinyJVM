package javax.net.ssl;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.Socket;

// A TLS client socket. The TCP connection and the TLS handshake happen in
// startHandshake(), or on the first use of the streams.
//
// Certificates are verified against the system CA bundle. The property
// "tinyjvm.tls.verify=false" turns the verification off (the connection is still
// encrypted); use it only for testing.
public class SSLSocket extends Socket {
    private final String host;
    private final int port;
    private final boolean verify;
    private int timeoutMs = 15000;
    private int handle = -1;
    private InputStream input;
    private OutputStream output;

    SSLSocket(String host, int port, boolean verify) {
        super();
        this.host = host;
        this.port = port;
        this.verify = verify;
    }

    public void setSoTimeout(int timeout) {
        this.timeoutMs = timeout;
    }

    public void startHandshake() throws IOException {
        if (handle >= 0) return;
        if (!TlsNative.available()) {
            throw new UnsupportedOperationException("TLS is not available on this platform");
        }
        handle = TlsNative.open(host, port, timeoutMs, verify);
    }

    public boolean isConnected() {
        return handle >= 0;
    }

    public InputStream getInputStream() throws IOException {
        startHandshake();
        if (input == null) {
            input = new InputStream() {
                public int read() throws IOException {
                    byte[] one = new byte[1];
                    int n = read(one, 0, 1);
                    return n < 0 ? -1 : one[0] & 0xFF;
                }

                public int read(byte[] b, int off, int len) throws IOException {
                    if (len == 0) return 0;
                    return TlsNative.read(handle, b, off, len);
                }

                public int available() throws IOException {
                    return TlsNative.available(handle);
                }

                public void close() throws IOException {
                    SSLSocket.this.close();
                }
            };
        }
        return input;
    }

    public OutputStream getOutputStream() throws IOException {
        startHandshake();
        if (output == null) {
            output = new OutputStream() {
                public void write(int b) throws IOException {
                    write(new byte[] {(byte) b}, 0, 1);
                }

                public void write(byte[] b, int off, int len) throws IOException {
                    if (len > 0) TlsNative.write(handle, b, off, len);
                }

                public void close() throws IOException {
                    SSLSocket.this.close();
                }
            };
        }
        return output;
    }

    public void close() throws IOException {
        if (handle >= 0) {
            TlsNative.close(handle);
            handle = -1;
        }
    }
}
