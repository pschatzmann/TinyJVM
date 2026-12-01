package tinyjvm.gui;

// A rectangle: the position and size of a widget, as the layouts compute it (see LinearLayout and the others).
public final class Bounds {
    public final int x;
    public final int y;
    public final int width;
    public final int height;

    public Bounds(int x, int y, int width, int height) {
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
    }

    public int right() {
        return x + width;
    }

    public int bottom() {
        return y + height;
    }

    public int centerX() {
        return x + width / 2;
    }

    public int centerY() {
        return y + height / 2;
    }

    // The rectangle made smaller by `d` on every side (larger for a negative `d`).
    public Bounds inset(int d) {
        return new Bounds(x + d, y + d, width - 2 * d, height - 2 * d);
    }

    public boolean contains(int px, int py) {
        return px >= x && py >= y && px < x + width && py < y + height;
    }

    @Override
    public String toString() {
        return "Bounds(" + x + ", " + y + ", " + width + ", " + height + ")";
    }
}
