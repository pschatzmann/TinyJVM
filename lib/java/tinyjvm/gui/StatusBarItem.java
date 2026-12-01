package tinyjvm.gui;

// One entry of a StatusBar: an icon, a text, or both. A subclass measures and draws itself; the stock items are
// StatusIconItem, StatusClock, StatusBattery, StatusWifi and StatusBluetooth.
public abstract class StatusBarItem {
    private boolean visible = true;

    public boolean isVisible() {
        return visible;
    }

    public void setVisible(boolean visible) {
        this.visible = visible;
    }

    // The width the item needs in a bar whose content is `height` pixels high (0: nothing to show).
    protected abstract int measureWidth(int height);

    // Draws the item into the rectangle (absolute); fg and bg are the bar's colors.
    protected abstract void draw(int x, int y, int width, int height, int fg, int bg);

    // Text vertically centered in the rectangle.
    protected static void textCentered(String text, int x, int y, int height, int color) {
        Canvas.text(Canvas.BODY, text, x, y + (height - Canvas.textHeight(Canvas.BODY)) / 2, color);
    }
}
