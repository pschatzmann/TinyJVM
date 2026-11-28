package java.security;

// A cryptographic key (java.security.Key).
/**
 * Common interface of keys.
 */
public interface Key {
    String getAlgorithm();

    String getFormat();

    byte[] getEncoded();
}
