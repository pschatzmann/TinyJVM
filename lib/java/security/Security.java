package java.security;

// No security properties are configured in TinyJVM.
public final class Security {
    private Security() {}

    public static String getProperty(String key) {
        return null;
    }
}
