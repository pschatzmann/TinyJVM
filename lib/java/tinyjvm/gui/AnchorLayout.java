package tinyjvm.gui;

// Places a rectangle at a corner, an edge or the center of a container, `margin` pixels from its border (a
// floating action button at the bottom right, a badge at the top right of an avatar).
//
//   fab.setBounds(new AnchorLayout(new Bounds(0, 0, 240, 320), 16).rect(AnchorLayout.BOTTOM_RIGHT, 56, 56));
public final class AnchorLayout {
    public static final int TOP_LEFT = 0;
    public static final int TOP_CENTER = 1;
    public static final int TOP_RIGHT = 2;
    public static final int CENTER_LEFT = 3;
    public static final int CENTER = 4;
    public static final int CENTER_RIGHT = 5;
    public static final int BOTTOM_LEFT = 6;
    public static final int BOTTOM_CENTER = 7;
    public static final int BOTTOM_RIGHT = 8;

    private final Bounds container;
    private final int margin;

    public AnchorLayout(Bounds container, int margin) {
        this.container = container;
        this.margin = margin;
    }

    public AnchorLayout(Bounds container) {
        this(container, 0);
    }

    // A `width` x `height` rectangle at the anchor (one of the constants above).
    public Bounds rect(int anchor, int width, int height) {
        int column = anchor % 3;  // 0 left, 1 center, 2 right
        int row = anchor / 3;     // 0 top, 1 center, 2 bottom
        int x = column == 0 ? container.x + margin
                : column == 1 ? container.centerX() - width / 2 : container.right() - margin - width;
        int y = row == 0 ? container.y + margin
                : row == 1 ? container.centerY() - height / 2 : container.bottom() - margin - height;
        return new Bounds(x, y, width, height);
    }
}
