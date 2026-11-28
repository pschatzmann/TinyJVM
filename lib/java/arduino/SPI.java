package arduino;

// The SPI bus: transfers bytes to a device and reads its replies (the Arduino SPI class).
public final class SPI {
    private SPI() {}

    public static final int MSBFIRST = 1;
    public static final int LSBFIRST = 0;
    public static final int SPI_MODE0 = 0;
    public static final int SPI_MODE1 = 1;
    public static final int SPI_MODE2 = 2;
    public static final int SPI_MODE3 = 3;

    public static native void begin();

    public static native void end();

    public static native void setFrequency(int hz);

    public static native void setDataMode(int mode);

    public static native void setBitOrder(int order);

    // Sends one byte and returns the reply (0..255).
    public static native int transfer(int value);

    // Sends the bytes and replaces them with the replies.
    public static native void transfer(byte[] buffer, int offset, int length);
}
