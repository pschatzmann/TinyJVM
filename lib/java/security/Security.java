package java.security;

// No security properties are configured in TinyJVM.
/**
 * Access to the security properties of the VM.
 */
public final class Security {
    private Security() {}

    public static String getProperty(String key) {
        return null;
    }
}
