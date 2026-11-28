package arduino;

// The I2C bus (the Arduino Wire library): write to a device, or request bytes from it.
public final class Wire {
    private Wire() {}

    public static native void begin();

    public static native void end();

    public static native void setClock(int hz);

    public static native void beginTransmission(int address);

    public static native void write(int value);

    // 0 on success.
    public static native int endTransmission();

    // Requests bytes from the device; returns how many can be read.
    public static native int requestFrom(int address, int quantity);

    public static native int available();

    // The next byte (0..255), or -1 when none is left.
    public static native int read();
}
