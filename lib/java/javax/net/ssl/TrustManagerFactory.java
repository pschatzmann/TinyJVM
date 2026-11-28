package javax.net.ssl;

import java.security.NoSuchAlgorithmException;

// Creates trust managers (javax.net.ssl.TrustManagerFactory). The VM has no trust store: the factory has no
// trust managers, so a connection is verified against the system CA bundle only.
public class TrustManagerFactory {
    private final String algorithm;

    private TrustManagerFactory(String algorithm) {
        this.algorithm = algorithm;
    }

    public static String getDefaultAlgorithm() {
        return "PKIX";
    }

    public static TrustManagerFactory getInstance(String algorithm) throws NoSuchAlgorithmException {
        return new TrustManagerFactory(algorithm);
    }

    public final String getAlgorithm() {
        return algorithm;
    }

    public final TrustManager[] getTrustManagers() {
        return new TrustManager[0];
    }
}
