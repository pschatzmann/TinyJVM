package tinyjvm.gui;

// A container whose content can be taller than the container: the content scrolls by dragging, and a thin bar at
// the right shows the position. The children are placed in content coordinates (y from 0 to the content height);
// the content height is the bottom of the lowest child, or setContentHeight().
//
// A drag that starts on a widget scrolls the content, unless the widget follows drags itself (a slider, a
// carousel); a touch that does not move is a tap on the widget under it.
public class ScrollContainer extends Container {
    private static final int DRAG_SLOP = 6;  // pixels a touch moves before it scrolls

    private int scrollY;
    private int contentHeight = -1;
    private int startY;
    private int startScroll;
    private boolean scrolling;
    private Widget target;  // the widget under the touch, gets a tap that does not move

    public ScrollContainer(int x, int y, int width, int height) {
        super(x, y, width, height);
    }

    // The height of the content (default: the bottom of the lowest child).
    public void setContentHeight(int height) {
        contentHeight = height;
    }

    public int contentHeight() {
        if (contentHeight >= 0) return contentHeight;
        int h = 0;
        for (Widget w : children) {
            if (w.isVisible() && w.y + w.height > h) h = w.y + w.height;
        }
        return h;
    }

    public int scrollY() {
        return scrollY;
    }

    // Scrolls to a position (0 shows the top).
    public void scrollTo(int y) {
        int max = Math.max(0, contentHeight() - height);
        scrollY = y < 0 ? 0 : y > max ? max : y;
    }

    @Override
    protected void paint(int ox, int oy) {
        absX = ox + x;
        absY = oy + y;
        scrollTo(scrollY);  // the content may have shrunk
        Canvas.clip(absX, absY, width, height);
        Canvas.fillRect(absX, absY, width, height, background);
        for (Widget w : children) {
            if (w.isVisible()) w.paint(absX, absY - scrollY);
        }
        int content = contentHeight();
        if (content > height) {
            int bar = Math.max(16, height * height / content);
            int by = absY + (height - bar) * scrollY / (content - height);
            Canvas.fillRoundRect(absX + width - 4, by, 3, bar, 1, Colors.OUTLINE);
        }
        Canvas.unclip();
    }

    @Override
    Widget hit(int ox, int oy, int px, int py) {
        if (!visible) return null;
        int ax = ox + x;
        int ay = oy + y;
        if (px < ax || py < ay || px >= ax + width || py >= ay + height) return null;
        Widget child = null;
        for (int i = children.size() - 1; i >= 0 && child == null; i--) {
            child = children.get(i).hit(ax, ay - scrollY, px, py);
        }
        // a widget that follows drags gets the touch itself; the others through the container
        if (child != null && child.wantsDrag()) return child;
        target = child;
        return this;
    }

    @Override
    protected void press(int px, int py) {
        startY = py;
        startScroll = scrollY;
        scrolling = false;
    }

    @Override
    protected void drag(int px, int py) {
        if (!scrolling && Math.abs(py - startY) > DRAG_SLOP) scrolling = true;
        if (scrolling) scrollTo(startScroll - (py - startY));
    }

    @Override
    protected void release(int px, int py) {
        if (!scrolling && target != null) {
            target.press(px, py);
            target.release(px, py);
        }
        target = null;
        scrolling = false;
    }
}
