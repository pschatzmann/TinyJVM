package tinyjvm.gui;

import java.util.ArrayList;

// The side navigation rail: a narrow column of destinations, each an icon (a name of Icons) with its label
// below, and a pill behind the selected icon - the counterpart of NavigationBar for wide screens.
public class NavigationRail extends Widget {
    public interface Listener {
        void changed(int index);
    }

    private final ArrayList<String> icons = new ArrayList<String>();
    private final ArrayList<String> labels = new ArrayList<String>();
    private int selected;
    private Listener listener;
    private int downIndex = -1;

    public NavigationRail(int x, int y, int width, int height) {
        super(x, y, width, height);
    }

    public void addDestination(String icon, String label) {
        icons.add(icon);
        labels.add(label);
    }

    public int selected() {
        return selected;
    }

    public void setSelected(int index) {
        if (index >= 0 && index < labels.size()) selected = index;
    }

    public void setListener(Listener listener) {
        this.listener = listener;
    }

    @Override
    protected void paint(int ox, int oy) {
        absX = ox + x;
        absY = oy + y;
        int n = labels.size();
        Canvas.fillRect(absX, absY, width, height, Colors.SURFACE_CONTAINER);
        if (n == 0) return;
        LinearLayout slots = new LinearLayout(new Bounds(absX, absY, width, height), LinearLayout.VERTICAL, 0);
        int pillW = Math.min(width - 16, 48);
        for (int i = 0; i < n; i++) {
            Bounds slot = slots.itemRect(i, n);
            boolean on = i == selected;
            int color = on ? Colors.ON_SECONDARY_CONTAINER : Colors.ON_SURFACE_VARIANT;
            int pillY = slot.centerY() - 16 - 6;
            if (on) Canvas.fillRoundRect(absX + (width - pillW) / 2, pillY, pillW, 32, 16, Colors.SECONDARY_CONTAINER);
            Icons.draw(icons.get(i), absX + width / 2 - 10, pillY + 6, 20, 20, color, 2);
            String label = labels.get(i);
            Canvas.text(Canvas.BODY, label, absX + (width - Canvas.textWidth(Canvas.BODY, label)) / 2, pillY + 34, color);
        }
    }

    private int indexAt(int py) {
        int n = labels.size();
        if (n == 0) return -1;
        int i = (py - absY) / Math.max(1, height / n);
        return i < 0 ? 0 : i >= n ? n - 1 : i;
    }

    @Override
    protected void press(int px, int py) {
        downIndex = indexAt(py);
    }

    @Override
    protected void release(int px, int py) {
        int i = indexAt(py);
        if (downIndex >= 0 && i == downIndex && containsLastPaint(px, py) && i != selected) {
            selected = i;
            if (listener != null) listener.changed(i);
        }
        downIndex = -1;
    }
}
