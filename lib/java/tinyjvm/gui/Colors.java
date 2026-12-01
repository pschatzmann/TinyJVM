package tinyjvm.gui;

// The colors of the widgets: the Material 3 baseline light scheme (0xRRGGBB).
public final class Colors {
    public static final int PRIMARY = 0x6750A4;
    public static final int ON_PRIMARY = 0xFFFFFF;
    public static final int PRIMARY_CONTAINER = 0xEADDFF;
    public static final int SECONDARY_CONTAINER = 0xE8DEF8;
    public static final int ON_SECONDARY_CONTAINER = 0x1D192B;
    public static final int SURFACE = 0xFEF7FF;
    public static final int SURFACE_CONTAINER = 0xF3EDF7;
    public static final int SURFACE_VARIANT = 0xE7E0EC;
    public static final int ON_SURFACE = 0x1D1B20;
    public static final int ON_SURFACE_VARIANT = 0x49454F;
    public static final int OUTLINE = 0x79747E;
    public static final int OUTLINE_VARIANT = 0xCAC4D0;
    public static final int ERROR = 0xB3261E;

    private Colors() {
    }

    // `a` mixed with `b`: 0 gives a, 1 gives b (e.g. a disabled color, faded towards the background).
    public static int blend(int a, int b, float amount) {
        int r = mix((a >> 16) & 0xFF, (b >> 16) & 0xFF, amount);
        int g = mix((a >> 8) & 0xFF, (b >> 8) & 0xFF, amount);
        int bl = mix(a & 0xFF, b & 0xFF, amount);
        return (r << 16) | (g << 8) | bl;
    }

    private static int mix(int a, int b, float amount) {
        return (int) (a + (b - a) * amount + 0.5f);
    }
}
