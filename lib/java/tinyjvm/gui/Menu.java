package tinyjvm.gui;

import java.util.ArrayList;

// A popup menu: a card with items; a tap on an item calls its handler and hides the menu. A tap on the
// scrim (outside the menu) calls the scrim handler.
public class Menu extends Container {
    public interface Item {
        void run();
    }

    private static final int SURFACE = 0xF3EDF7;
    private static final int ON_SURFACE = 0x1D1B20;
    private static final int ROW = 40;

    private final ArrayList<String> labels = new ArrayList<String>();
    private final ArrayList<Item> items = new ArrayList<Item>();
    private Runnable onScrim;
    private int downRow = -1;

    public Menu(int x, int y, int width) {
        super(x, y, width, 0);
        this.visible = false;
    }

    public void addItem(String label, Item item) {
        labels.add(label);
        items.add(item);
        this.height = labels.size() * ROW + 8;
    }

    // Removes all items, so that the menu can be filled again.
    public void clear() {
        labels.clear();
        items.clear();
        this.height = 8;
    }

    public void setOnScrim(Runnable handler) {
        onScrim = handler;
    }

    public void show() {
        visible = true;
    }

    @Override
    protected void paint(int ox, int oy) {
        absX = ox + x;
        absY = oy + y;
        Canvas.fillRoundRect(absX, absY, width, height, 12, SURFACE);
        for (int i = 0; i < labels.size(); i++) {
            Canvas.text(Canvas.BODY, labels.get(i), absX + 16, absY + 8 + i * ROW + 10, ON_SURFACE);
        }
    }

    @Override
    Widget hit(int ox, int oy, int px, int py) {
        return visible ? this : null;  // the menu takes every touch: an item or the scrim
    }

    @Override
    protected void press(int px, int py) {
        downRow = rowAt(py);
    }

    @Override
    protected void release(int px, int py) {
        if (!containsLastPaint(px, py)) {
            visible = false;
            if (onScrim != null) onScrim.run();
            return;
        }
        int row = rowAt(py);
        if (row >= 0 && row == downRow) {
            visible = false;
            items.get(row).run();
        }
        downRow = -1;
    }

    private int rowAt(int py) {
        int row = (py - absY - 8) / ROW;
        return row >= 0 && row < labels.size() ? row : -1;
    }
}
