package tinyjvm.gui;

// A modal dialog: a panel with a title and a message, over a scrim. Show it with show(); its buttons
// are children added with add(). The panel hides itself when a tap lands on the scrim.
public class Dialog extends Container {
    private static final int SCRIM = 0x000000;
    private static final int SURFACE = 0xF3EDF7;
    private static final int ON_SURFACE = 0x1D1B20;
    private static final int VARIANT = 0x49454F;

    private final String title;
    private final String message;
    private Runnable onScrim;

    public Dialog(int x, int y, int width, int height, String title, String message) {
        super(x, y, width, height);
        this.title = title;
        this.message = message;
        this.visible = false;
    }

    public void show() {
        visible = true;
    }

    public void hide() {
        visible = false;
    }

    // Called when a tap on the scrim has hidden the dialog.
    public void setOnScrim(Runnable onScrim) {
        this.onScrim = onScrim;
    }

    @Override
    protected void paint(int ox, int oy) {
        absX = ox + x;
        absY = oy + y;
        Canvas.fillRoundRect(absX, absY, width, height, 28, SURFACE);
        Canvas.text(Canvas.TITLE, title, absX + 24, absY + 20, ON_SURFACE);
        Canvas.text(Canvas.BODY, message, absX + 24, absY + 20 + Canvas.textHeight(Canvas.TITLE) + 8, VARIANT);
        super.paint(ox, oy);
    }

    @Override
    Widget hit(int ox, int oy, int px, int py) {
        if (!visible) return null;
        Widget child = super.hit(ox, oy, px, py);
        if (child != null && child != this) return child;
        return this;  // the dialog is modal: it takes every touch, on a button, on the panel or on the scrim
    }

    @Override
    protected void release(int px, int py) {
        if (!containsLastPaint(px, py)) {
            visible = false;
            if (onScrim != null) onScrim.run();
        }
    }
}
