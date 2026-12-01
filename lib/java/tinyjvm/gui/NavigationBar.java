package tinyjvm.gui;

import java.util.ArrayList;

// The bottom navigation bar: destinations, each an icon (a name of Icons) with its label below, and a pill
// behind the selected one. A destination without an icon shows its label in the pill. The listener gets the
// index of the new destination.
public class NavigationBar extends Widget {
    public interface Listener {
        void changed(int index);
    }

    private static final int PILL = 0xE8DEF8;
    private static final int ON_SURFACE = 0x1D1B20;
    private static final int VARIANT = 0x49454F;

    private final ArrayList<String> labels = new ArrayList<String>();
    private final ArrayList<String> icons = new ArrayList<String>();
    private int selected;
    private Listener listener;
    private int downIndex = -1;

    public NavigationBar(int x, int y, int width, int height) {
        super(x, y, width, height);
    }

    public void addDestination(String label) {
        addDestination(null, label);
    }

    // A destination with an icon (a name of Icons, or null for none).
    public void addDestination(String icon, String label) {
        icons.add(icon);
        labels.add(label);
    }

    public int selected() {
        return selected;
    }

    public void setSelected(int index) {
        selected = index;
    }

    public void setListener(Listener listener) {
        this.listener = listener;
    }

    private int slotWidth() {
        return labels.isEmpty() ? width : width / labels.size();
    }

    @Override
    protected void paint(int ox, int oy) {
        absX = ox + x;
        absY = oy + y;
        Canvas.fillRect(absX, absY, width, height, 0xF3EDF7);
        int n = labels.size();
        if (n == 0) return;
        int sw = slotWidth();
        for (int i = 0; i < n; i++) {
            String label = labels.get(i);
            String icon = icons.get(i);
            int lw = Canvas.textWidth(Canvas.BODY, label);
            int sx = absX + i * sw;
            int color = i == selected ? ON_SURFACE : VARIANT;
            if (icon != null) {
                // the icon in the pill, the label below
                int pillW = Math.min(sw - 8, 56);
                if (i == selected) Canvas.fillRoundRect(sx + (sw - pillW) / 2, absY + 4, pillW, 28, 14, PILL);
                Icons.draw(icon, sx + sw / 2 - 10, absY + 8, 20, 20, color, 2);
                Canvas.text(Canvas.BODY, label, sx + (sw - lw) / 2, absY + 34, color);
                continue;
            }
            if (i == selected) {
                Canvas.fillRoundRect(sx + (sw - 56) / 2, absY + 4, 56, 28, 14, PILL);
            }
            Canvas.text(Canvas.BODY, label, sx + (sw - lw) / 2, absY + height - 22, color);
        }
    }

    private int indexAt(int px) {
        int i = (px - absX) / slotWidth();
        return i >= 0 && i < labels.size() ? i : -1;
    }

    @Override
    protected void press(int px, int py) {
        downIndex = indexAt(px);
    }

    @Override
    protected void release(int px, int py) {
        int i = indexAt(px);
        if (downIndex >= 0 && i == downIndex && containsLastPaint(px, py) && i != selected) {
            selected = i;
            if (listener != null) listener.changed(i);
        }
        downIndex = -1;
    }
}
