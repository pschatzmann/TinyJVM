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
