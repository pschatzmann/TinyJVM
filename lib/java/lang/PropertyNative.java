package java.lang;

// Native access to the system properties that the program set (see src/tinyjvm/Builtins.h).
public final class PropertyNative {
    private PropertyNative() {
    }

    // The names of the properties set with System.setProperty, or cleared with System.clearProperty.
    public static native String[] userNames();
}
