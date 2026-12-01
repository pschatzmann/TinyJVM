package tinyjvm.gui;

import java.util.ArrayList;

// The system status bar at the top of the screen (24 pixels high): the time at the left; Bluetooth, WiFi and the
// battery at the right, the battery at the edge. The stock items are clock(), bluetooth(), wifi() and battery():
// give them the device's state (wifi().setRssi(...), battery().setLevel(...)), or hide them. addLeft() and
// addRight() add more items (a StatusIconItem, or a StatusBarItem of your own); a right item goes left of the
// ones already there, so the system icons stay at the edge. When the bar is too narrow, the right items win.
public class StatusBar extends Widget {
    public static final int HEIGHT = 24;

    private final StatusClock clock = new StatusClock();
    private final StatusBattery battery = new StatusBattery();
    private final StatusWifi wifi = new StatusWifi();
    private final StatusBluetooth bluetooth = new StatusBluetooth();
    private final ArrayList<StatusBarItem> left = new ArrayList<StatusBarItem>();
    private final ArrayList<StatusBarItem> right = new ArrayList<StatusBarItem>();  // left to right
    private int background = Colors.SURFACE_CONTAINER;
    private int foreground = Colors.ON_SURFACE;
    private int padding = 8;
    private int spacing = 6;
    private Runnable onClick;
    private boolean down;

    public StatusBar(int x, int y, int width) {
        super(x, y, width, HEIGHT);
        left.add(clock);
        right.add(bluetooth);
        right.add(wifi);
        right.add(battery);
    }

    public StatusClock clock() {
        return clock;
    }

    public StatusBattery battery() {
        return battery;
    }

    public StatusWifi wifi() {
        return wifi;
    }

    public StatusBluetooth bluetooth() {
        return bluetooth;
    }

    // Adds an item at the left, after the items there.
    public void addLeft(StatusBarItem item) {
        remove(item);
        left.add(item);
    }

    // Adds an item at the right, left of the items there.
    public void addRight(StatusBarItem item) {
        remove(item);
        right.add(0, item);
    }

    public boolean remove(StatusBarItem item) {
        return left.remove(item) || right.remove(item);
    }

    // The bar's colors (default: the surface and its text color).
    public void setColors(int backgroundRgb, int foregroundRgb) {
        background = backgroundRgb;
        foreground = foregroundRgb;
    }

    // The room at both edges and between the items, in pixels (default 8 and 6).
    public void setPadding(int padding) {
        this.padding = padding;
    }

    public void setSpacing(int spacing) {
        this.spacing = spacing;
    }

    // Called when the bar is tapped (e.g. to open quick settings).
    public void setOnClick(Runnable handler) {
        onClick = handler;
    }

    @Override
    protected void paint(int ox, int oy) {
        absX = ox + x;
        absY = oy + y;
        Canvas.fillRect(absX, absY, width, height, background);
        int margin = height / 5;
        int itemH = Math.max(6, height - 2 * margin);
        int itemY = absY + (height - itemH) / 2;
        int edge = absX + width - padding;
        for (int i = right.size() - 1; i >= 0; i--) {
            StatusBarItem item = right.get(i);
            if (!item.isVisible()) continue;
            int w = item.measureWidth(itemH);
            if (w <= 0) continue;
            if (edge - w < absX + padding) break;
            edge -= w;
            item.draw(edge, itemY, w, itemH, foreground, background);
            edge -= spacing;
        }
        int cx = absX + padding;
        for (StatusBarItem item : left) {
            if (!item.isVisible()) continue;
            int w = item.measureWidth(itemH);
            if (w <= 0) continue;
            if (cx + w > edge) break;
            item.draw(cx, itemY, w, itemH, foreground, background);
            cx += w + spacing;
        }
    }

    @Override
    protected void press(int px, int py) {
        down = true;
    }

    @Override
    protected void release(int px, int py) {
        if (down && containsLastPaint(px, py) && onClick != null) onClick.run();
        down = false;
    }
}
