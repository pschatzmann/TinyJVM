package tinyjvm.gui;

import java.util.ArrayList;

// A horizontal row of items (children added with add()) that scrolls by a drag; the listener gets the index of
// the item nearest the start of the view after a drag. The items are laid out by the carousel.
//
// The carousel takes the touches on its items: a drag scrolls, and a touch that does not move is a tap on the item.
public class Carousel extends Container {
    private static final int DRAG_SLOP = 6;  // pixels a touch moves before it scrolls

    public interface Listener {
        void changed(int index);
    }

    private final int itemWidth;
    private final int gap;
    private int offset;
    private int dragStart;
    private int dragOffset;
    private Listener listener;
    private boolean dragging;
    private Widget target;  // the item under the touch, gets a tap that does not move
    private final ArrayList<Widget> items = new ArrayList<Widget>();

    public Carousel(int x, int y, int width, int height, int itemWidth, int gap) {
        super(x, y, width, height);
        this.itemWidth = itemWidth;
        this.gap = gap;
    }

    public void setListener(Listener listener) {
        this.listener = listener;
    }

    @Override
    public void add(Widget child) {
        items.add(child);
        super.add(child);
        place();
    }

    private void place() {
        for (int i = 0; i < items.size(); i++) {
            items.get(i).setBounds(i * (itemWidth + gap) - offset, 0, itemWidth, height);
        }
    }

    @Override
    protected void paint(int ox, int oy) {
        absX = ox + x;
        absY = oy + y;
        Canvas.clip(absX, absY, width, height);
        super.paint(ox, oy);
        Canvas.unclip();
    }

    @Override
    Widget hit(int ox, int oy, int px, int py) {
        if (!visible) return null;
        int ax = ox + x;
        int ay = oy + y;
        if (px < ax || py < ay || px >= ax + width || py >= ay + height) return null;
        Widget child = null;
        for (int i = children.size() - 1; i >= 0 && child == null; i--) child = children.get(i).hit(ax, ay, px, py);
        target = child;
        return this;
    }

    @Override
    protected void press(int px, int py) {
        dragStart = px;
        dragOffset = offset;
        dragging = false;
    }

    @Override
    protected boolean wantsDrag() {
        return true;
    }

    @Override
    protected void drag(int px, int py) {
        if (!dragging && Math.abs(px - dragStart) > DRAG_SLOP) dragging = true;
        if (!dragging) return;
        int max = Math.max(0, items.size() * (itemWidth + gap) - gap - width);
        offset = Math.max(0, Math.min(max, dragOffset - (px - dragStart)));
        place();
    }

    @Override
    protected void release(int px, int py) {
        Widget tapped = dragging ? null : target;
        target = null;
        if (tapped != null) {
            dragging = false;
            tapped.press(px, py);
            tapped.release(px, py);
            return;
        }
        if (!dragging) return;
        dragging = false;
        int index = (offset + itemWidth / 2) / (itemWidth + gap);
        int snapped = index * (itemWidth + gap);
        offset = snapped;
        place();
        if (listener != null) listener.changed(index);
    }
}
