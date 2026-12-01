package tinyjvm.gui;

// The keypad of a TimeField: 1-9, ':', 0 and backspace in a 3 x 4 grid, and Done across the full width below.
// Keys that cannot give a valid time are faded and do nothing; Done works when the entry is a time or empty.
// Hidden at first: the field's focus handler shows it.
public class TimeKeypad extends Widget {
    private static final String[] LABELS = {"1", "2", "3", "4", "5", "6", "7", "8", "9", ":", "0", "<-", "Done"};
    private static final int COLON = 9;
    private static final int ZERO = 10;
    private static final int BACKSPACE = 11;
    private static final int DONE = 12;

    private TimeField target;
    private int downKey = -1;

    public TimeKeypad(int x, int y, int width, int height) {
        super(x, y, width, height);
        visible = false;
    }

    // The field the keys go to.
    public void setTarget(TimeField field) {
        target = field;
    }

    private boolean enabled(int key) {
        if (target == null) return false;
        if (key == BACKSPACE) return !target.isEmpty();
        if (key == DONE) return target.isEmpty() || target.isComplete();
        return target.accepts(charOf(key));
    }

    private static char charOf(int key) {
        return key == ZERO ? '0' : key == COLON ? ':' : (char) ('1' + key);
    }

    // The key's rectangle (absolute, as last painted).
    private Bounds keyBounds(int key) {
        int gap = 4;
        int w = (width - 4 * gap) / 3;
        int h = (height - 6 * gap) / 5;
        if (key == DONE) return new Bounds(absX + gap, absY + gap + 4 * (h + gap), width - 2 * gap, h);
        return new Bounds(absX + gap + (key % 3) * (w + gap), absY + gap + (key / 3) * (h + gap), w, h);
    }

    @Override
    protected void paint(int ox, int oy) {
        absX = ox + x;
        absY = oy + y;
        Canvas.fillRect(absX, absY, width, height, Colors.SURFACE_VARIANT);
        int lh = Canvas.textHeight(Canvas.TITLE);
        for (int i = 0; i < LABELS.length; i++) {
            Bounds k = keyBounds(i);
            boolean on = enabled(i);
            int bg = i == DONE && on ? Colors.PRIMARY : Colors.SURFACE;
            if (i == downKey && on) bg = Colors.SECONDARY_CONTAINER;
            int fg = i == DONE && on ? Colors.ON_PRIMARY : Colors.ON_SURFACE;
            if (!on) fg = Colors.blend(Colors.ON_SURFACE, bg, 0.75f);
            Canvas.fillRoundRect(k.x, k.y, k.width, k.height, 12, bg);
            Canvas.text(Canvas.TITLE, LABELS[i], k.centerX() - Canvas.textWidth(Canvas.TITLE, LABELS[i]) / 2,
                    k.centerY() - lh / 2, fg);
        }
    }

    private int keyAt(int px, int py) {
        for (int i = 0; i < LABELS.length; i++) {
            if (keyBounds(i).contains(px, py)) return i;
        }
        return -1;
    }

    @Override
    protected void press(int px, int py) {
        downKey = keyAt(px, py);
    }

    @Override
    protected void release(int px, int py) {
        int key = keyAt(px, py);
        if (key >= 0 && key == downKey) press(key);
        downKey = -1;
    }

    // Presses a key (as a tap on it): 0-8 are "1"-"9", then ':', "0", backspace and Done. Faded keys do nothing.
    public void press(int key) {
        if (!enabled(key)) return;
        if (key == BACKSPACE) {
            target.backspace();
        } else if (key == DONE) {
            target.submit();
        } else {
            target.insert(charOf(key));
        }
    }
}
