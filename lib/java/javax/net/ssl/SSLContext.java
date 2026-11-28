package javax.net.ssl;

// The TLS context: TLS 1.3 client connections only.
public class SSLContext {
    private final String protocol;

    private SSLContext(String protocol) {
        this.protocol = protocol;
    }

    public static SSLContext getInstance(String protocol) throws java.security.NoSuchAlgorithmException {
        if (!"TLS".equals(protocol) && !"TLSv1.3".equals(protocol)) {
            throw new java.security.NoSuchAlgorithmException(protocol);
        }
        return new SSLContext(protocol);
    }

    public static SSLContext getDefault() throws java.security.NoSuchAlgorithmException {
        return getInstance("TLS");
    }

    public String getProtocol() {
        return protocol;
    }

    public SSLSocketFactory getSocketFactory() {
        return SSLSocketFactory.getDefault();
    }

    // The key and trust managers are not used: the VM verifies server certificates against the system CA bundle.
    public void init(KeyManager[] km, TrustManager[] tm, java.security.SecureRandom random)
            throws java.security.KeyManagementException {
    }
}
