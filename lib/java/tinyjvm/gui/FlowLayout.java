package tinyjvm.gui;

// Items of different widths, left to right, wrapping to a new row when the next one does not fit (rows of chips
// or tags). next() must be called for the items in order.
//
//   FlowLayout flow = new FlowLayout(new Bounds(8, 44, 224, 100), 6);
//   for (Chip chip : chips) chip.setBounds(flow.next(chip.preferredWidth(), 32));
public final class FlowLayout {
    private final Bounds container;
    private final int spacing;
    private int cursorX;
    private int cursorY;
    private int rowHeight;

    public FlowLayout(Bounds container, int spacing) {
        this.container = container;
        this.spacing = spacing;
        reset();
    }

    public FlowLayout(Bounds container) {
        this(container, 8);
    }

    // The bounds of the next item, on a new row when it does not fit on this one.
    public Bounds next(int width, int height) {
        if (cursorX != container.x && cursorX + width > container.right()) {
            cursorX = container.x;
            cursorY += rowHeight + spacing;
            rowHeight = 0;
        }
        Bounds rect = new Bounds(cursorX, cursorY, width, height);
        cursorX += width + spacing;
        if (height > rowHeight) rowHeight = height;
        return rect;
    }

    // Starts again at the top left.
    public void reset() {
        cursorX = container.x;
        cursorY = container.y;
        rowHeight = 0;
    }

    // The height of the items placed since the last reset().
    public int totalHeight() {
        return (cursorY - container.y) + rowHeight;
    }
}
