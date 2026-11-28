package java.security;

// A cryptographic key (java.security.Key).
public interface Key {
    String getAlgorithm();

    String getFormat();

    byte[] getEncoded();
}
