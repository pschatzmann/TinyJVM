package tinyjvm.gui;

import java.util.ArrayList;

// A row of connected segments; one is selected. The listener gets the index of the new selection.
public class SegmentedButton extends Widget {
    public interface Listener {
        void changed(int index);
    }

    private static final int OUTLINE = 0x79747E;
    private static final int SELECTED = 0xE8DEF8;
    private static final int ON_SURFACE = 0x1D1B20;

    private final ArrayList<String> segments = new ArrayList<String>();
    private int selected = -1;
    private Listener listener;
    private int downIndex = -1;

    public SegmentedButton(int x, int y, int width, int height) {
        super(x, y, width, height);
    }

    public void addSegment(String label) {
        segments.add(label);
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

    private int segmentWidth() {
        return segments.isEmpty() ? width : width / segments.size();
    }

    @Override
    protected void paint(int ox, int oy) {
        absX = ox + x;
        absY = oy + y;
        int n = segments.size();
        if (n == 0) return;
        int sw = segmentWidth();
        Canvas.fillRoundRect(absX, absY, width, height, height / 2, OUTLINE);
        for (int i = 0; i < n; i++) {
            int sx = absX + i * sw;
            int inset = i == 0 || i == n - 1 ? 1 : 0;
            Canvas.fillRect(sx + 1, absY + 1, sw - 2, height - 2, i == selected ? SELECTED : 0xFEF7FF);
            String label = segments.get(i);
            int tx = sx + (sw - Canvas.textWidth(Canvas.BODY, label)) / 2;
            Canvas.text(Canvas.BODY, label, tx + inset * 0, absY + (height - Canvas.textHeight(Canvas.BODY)) / 2, ON_SURFACE);
        }
    }

    private int indexAt(int px) {
        int sw = segmentWidth();
        int i = (px - absX) / sw;
        return i >= 0 && i < segments.size() ? i : -1;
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
