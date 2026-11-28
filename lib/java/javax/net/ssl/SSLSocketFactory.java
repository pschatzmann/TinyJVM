package javax.net.ssl;

import java.io.IOException;
import java.net.Socket;

public class SSLSocketFactory {
    private SSLSocketFactory() {}

    public static SSLSocketFactory getDefault() {
        return new SSLSocketFactory();
    }

    // The socket connects and handshakes on first use (or on startHandshake()).
    public Socket createSocket(String host, int port) throws IOException {
        return new SSLSocket(host, port, verifyCertificates());
    }

    public String[] getDefaultCipherSuites() {
        return new String[] {"TLS_AES_128_GCM_SHA256", "TLS_CHACHA20_POLY1305_SHA256"};
    }

    static boolean verifyCertificates() {
        return !"false".equals(System.getProperty("tinyjvm.tls.verify", "true"));
    }
}
