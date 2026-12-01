package tinyjvm.gui;

// The drawing primitives of the device. Colors are 0xRRGGBB. Fonts: BODY, TITLE, HEADLINE.
public final class Canvas {
    public static final int BODY = 0;
    public static final int TITLE = 1;
    public static final int HEADLINE = 2;

    private Canvas() {
    }

    static native boolean open0();

    static native boolean pump0();

    static native int event0();

    static native int width0();

    static native int height0();

    static native void fillRect0(int x, int y, int width, int height, int rgb);

    static native void fillRoundRect0(int x, int y, int width, int height, int radius, int rgb);

    static native void text0(int font, String text, int x, int y, int rgb);

    static native int textWidth0(int font, String text);

    static native int textHeight0(int font);

    static native void clip0(int x, int y, int width, int height);

    static native void unclip0();

    static native void present0();

    static native boolean touched0();

    static native int touchX0();

    static native int touchY0();

    static native void line0(int x0, int y0, int x1, int y1, int rgb);

    static native void circle0(int cx, int cy, int r, int rgb);

    static native void fillCircle0(int cx, int cy, int r, int rgb);

    static native void arc0(int cx, int cy, int r, int startDegrees, int endDegrees, int thickness, int rgb);

    static native boolean screenshot0(String path, int x, int y, int width, int height);

    // Opens the display. Returns false if it cannot be opened.
    public static boolean open() {
        return open0();
    }

    // Processes the window events; returns false once the window is closed.
    public static boolean pump() {
        return pump0();
    }

    // The next raw input event (type << 24 | code), or -1: type 1 is a typed character, type 2 a key.
    static int event() {
        return event0();
    }

    public static int width() {
        return width0();
    }

    public static int height() {
        return height0();
    }

    public static void clear(int rgb) {
        fillRect0(0, 0, width0(), height0(), rgb);
    }

    public static void fillRect(int x, int y, int width, int height, int rgb) {
        fillRect0(x, y, width, height, rgb);
    }

    public static void fillRoundRect(int x, int y, int width, int height, int radius, int rgb) {
        fillRoundRect0(x, y, width, height, radius, rgb);
    }

    public static void text(int font, String text, int x, int y, int rgb) {
        text0(font, text, x, y, rgb);
    }

    public static int textWidth(int font, String text) {
        return textWidth0(font, text);
    }

    public static int textHeight(int font) {
        return textHeight0(font);
    }

    public static void clip(int x, int y, int width, int height) {
        clip0(x, y, width, height);
    }

    public static void unclip() {
        unclip0();
    }

    public static void present() {
        present0();
    }

    // A one-pixel line.
    public static void line(int x0, int y0, int x1, int y1, int rgb) {
        line0(x0, y0, x1, y1, rgb);
    }

    // The outline and the filled disc of a circle.
    public static void circle(int cx, int cy, int r, int rgb) {
        circle0(cx, cy, r, rgb);
    }

    public static void fillCircle(int cx, int cy, int r, int rgb) {
        fillCircle0(cx, cy, r, rgb);
    }

    // An arc: angles in degrees, clockwise from 3 o'clock (an end below the start wraps through 0); the
    // stroke is `thickness` pixels wide, inside the radius.
    public static void arc(int cx, int cy, int r, int startDegrees, int endDegrees, int thickness, int rgb) {
        arc0(cx, cy, r, startDegrees, endDegrees, thickness, rgb);
    }

    // Writes a rectangle of the last frame as a 24-bit BMP file (through the VM's file system). False when it
    // cannot be written.
    public static boolean screenshot(String path, int x, int y, int width, int height) {
        return screenshot0(path, x, y, width, height);
    }

    // Whether the screen is touched, and where (valid when touched).
    static boolean touched() {
        return touched0();
    }

    static int touchX() {
        return touchX0();
    }

    static int touchY() {
        return touchY0();
    }
}
