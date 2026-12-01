package tinyjvm.gui;

// Two panes side by side or one above the other (navigation and content, a list and its details). The first pane
// is `firstSize` pixels along the axis, the second takes the rest after the gutter.
//
//   SplitLayout split = SplitLayout.ratio(new Bounds(0, 36, 240, 284), LinearLayout.HORIZONTAL, 0.35f, 4);
//   rail.setBounds(split.firstRect());
//   content.setBounds(split.secondRect());
public final class SplitLayout {
    private final Bounds container;
    private final int axis;
    private final int firstSize;
    private final int gutter;

    public SplitLayout(Bounds container, int axis, int firstSize, int gutter) {
        this.container = container;
        this.axis = axis;
        this.firstSize = firstSize;
        this.gutter = gutter;
    }

    // A split by proportion: `firstRatio` of the extent for the first pane (0.3f for 30/70).
    public static SplitLayout ratio(Bounds container, int axis, float firstRatio, int gutter) {
        int total = axis == LinearLayout.HORIZONTAL ? container.width : container.height;
        return new SplitLayout(container, axis, (int) (total * firstRatio), gutter);
    }

    public Bounds firstRect() {
        if (axis == LinearLayout.HORIZONTAL) return new Bounds(container.x, container.y, firstSize, container.height);
        return new Bounds(container.x, container.y, container.width, firstSize);
    }

    public Bounds secondRect() {
        int offset = firstSize + gutter;
        if (axis == LinearLayout.HORIZONTAL) {
            return new Bounds(container.x + offset, container.y, container.width - offset, container.height);
        }
        return new Bounds(container.x, container.y + offset, container.width, container.height - offset);
    }
}
