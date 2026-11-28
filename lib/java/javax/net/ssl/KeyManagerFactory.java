package javax.net.ssl;

import java.security.NoSuchAlgorithmException;

// Creates key managers (javax.net.ssl.KeyManagerFactory). The VM has no keys: the factory has no key managers.
public class KeyManagerFactory {
    private final String algorithm;

    private KeyManagerFactory(String algorithm) {
        this.algorithm = algorithm;
    }

    public static String getDefaultAlgorithm() {
        return "SunX509";
    }

    public static KeyManagerFactory getInstance(String algorithm) throws NoSuchAlgorithmException {
        return new KeyManagerFactory(algorithm);
    }

    public final String getAlgorithm() {
        return algorithm;
    }

    public final KeyManager[] getKeyManagers() {
        return new KeyManager[0];
    }
}
