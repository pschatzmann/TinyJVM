package tinyjvm.gui;

// A circular progress indicator for a fraction in [0, 1]: a ring drawn as dots around the circle.
public class CircularProgressIndicator extends Widget {
    private static final int ACTIVE = 0x6750A4;
    private static final int TRACK = 0xE7E0EC;

    private float value;

    public CircularProgressIndicator(int x, int y, int size, float value) {
        super(x, y, size, size);
        setValue(value);
    }

    public void setValue(float value) {
        this.value = Math.max(0f, Math.min(1f, value));
    }

    @Override
    protected void paint(int ox, int oy) {
        absX = ox + x;
        absY = oy + y;
        int r = width / 2 - 2;
        int thickness = Math.max(3, width / 12);
        int cx = absX + width / 2;
        int cy = absY + height / 2;
        // the track, then the progress clockwise from 12 o'clock (270 degrees)
        Canvas.arc(cx, cy, r, 0, 360, thickness, TRACK);
        int sweep = (int) (360 * Math.max(0f, Math.min(1f, value)));
        if (sweep > 0) Canvas.arc(cx, cy, r, 270, 270 + sweep, thickness, ACTIVE);
    }
}
