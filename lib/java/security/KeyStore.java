package java.security;

// Key and certificate storage (java.security.KeyStore). The VM has no key store: loading fails and no entries exist.
/**
 * A store of keys and certificates. It is held in memory.
 */
public class KeyStore {
    private final String type;

    private KeyStore(String type) {
        this.type = type;
    }

    public static KeyStore getInstance(String type) throws KeyStoreException {
        if (type == null) throw new KeyStoreException("type is null");
        return new KeyStore(type);
    }

    public static String getDefaultType() {
        return "jks";
    }

    public final String getType() {
        return type;
    }

    public final int size() throws KeyStoreException {
        return 0;
    }

    public final void load(java.io.InputStream stream, char[] password) throws java.io.IOException,
            GeneralSecurityException {
        throw new GeneralSecurityException("key stores are not supported");
    }
}
