package javax.net.ssl;

// A TLS session (javax.net.ssl.SSLSession). The VM's TLS connections do not expose their sessions.
public interface SSLSession {
    String getPeerHost();

    String getProtocol();

    String getCipherSuite();
}
