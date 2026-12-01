package tinyjvm.gui;

// Items evenly spaced on a circle (a dial, the menu of a round display). The first item is at 12 o'clock and
// the others follow clockwise; `startDegrees` turns the whole ring.
//
//   RadialLayout dial = new RadialLayout(new Bounds(0, 40, 240, 240), 90, 0);
//   for (int i = 0; i < 6; i++) items[i].setBounds(dial.itemRect(i, 6, 36, 36));
public final class RadialLayout {
    private final Bounds container;
    private final int radius;
    private final float startDegrees;

    public RadialLayout(Bounds container, int radius, float startDegrees) {
        this.container = container;
        this.radius = radius;
        this.startDegrees = startDegrees;
    }

    public RadialLayout(Bounds container, int radius) {
        this(container, radius, 0);
    }

    // The `index`-th of `count` items, a `width` x `height` rectangle centered on its point of the circle.
    public Bounds itemRect(int index, int count, int width, int height) {
        if (count <= 0) count = 1;
        double radians = Math.toRadians(startDegrees + 360.0 * index / count);
        int cx = container.centerX() + (int) (radius * Math.sin(radians));
        int cy = container.centerY() - (int) (radius * Math.cos(radians));
        return new Bounds(cx - width / 2, cy - height / 2, width, height);
    }
}
