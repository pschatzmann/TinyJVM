package java.lang;

// Native access to the system properties that the program set (see src/tinyjvm/Builtins.h).
/**
 * Native access to the platform properties (user names and similar values) used by System.getProperty.
 */
public final class PropertyNative {
    private PropertyNative() {
    }

    // The names of the properties set with System.setProperty, or cleared with System.clearProperty.
    public static native String[] userNames();
}
