package tinyjvm.gui;

// The on-screen keyboard: letters, backspace and enter. It is shown while a text input has the focus; a key
// tap is typed into that input. The keyboard is a child of the screen, added last.
public class Keyboard extends Widget {
    private static final String[] ROWS = {"qwertyuiop", "asdfghjkl", "zxcvbnm"};
    private static final int KEY = 0xE8DEF8;
    private static final int KEY_SPECIAL = 0xCAC4D0;
    private static final int BACKGROUND = 0xE7E0EC;
    private static final int ON_SURFACE = 0x1D1B20;

    private boolean down;

    public Keyboard(int x, int y, int width, int height) {
        super(x, y, width, height);
        this.visible = false;
    }

    private int keyWidth() {
        return (width - 8) / 10;
    }

    private int rowHeight() {
        return (height - 8) / 4;
    }

    @Override
    protected void paint(int ox, int oy) {
        absX = ox + x;
        absY = oy + y;
        Canvas.fillRect(absX, absY, width, height, BACKGROUND);
        int kw = keyWidth();
        int kh = rowHeight();
        for (int r = 0; r < ROWS.length; r++) {
            String row = ROWS[r];
            int indent = r == 1 ? kw / 2 : 0;
            for (int i = 0; i < row.length(); i++) {
                drawKey(absX + 4 + indent + i * kw, absY + 4 + r * kh, kw - 3, kh - 3, String.valueOf(row.charAt(i)), KEY);
            }
        }
        // Row 3 ends with backspace; row 4 has space and enter.
        drawKey(absX + 4 + 7 * kw, absY + 4 + 2 * kh, 3 * kw - 3, kh - 3, "del", KEY_SPECIAL);
        drawKey(absX + 4, absY + 4 + 3 * kh, 6 * kw - 3, kh - 3, "space", KEY);
        drawKey(absX + 4 + 6 * kw, absY + 4 + 3 * kh, 4 * kw - 3, kh - 3, "enter", KEY_SPECIAL);
    }

    private void drawKey(int x0, int y0, int w, int h, String label, int color) {
        Canvas.fillRoundRect(x0, y0, w, h, 6, color);
        int tx = x0 + (w - Canvas.textWidth(Canvas.BODY, label)) / 2;
        Canvas.text(Canvas.BODY, label, tx, y0 + (h - Canvas.textHeight(Canvas.BODY)) / 2, ON_SURFACE);
    }

    // The key code under a touch point: a character, 8 for backspace, 10 for enter, or -1.
    private int keyAt(int px, int py) {
        int kw = keyWidth();
        int kh = rowHeight();
        int col = (px - absX - 4);
        int row = (py - absY - 4) / kh;
        int rx = px - absX - 4;
        if (row == 3) {
            if (rx < 6 * kw) return ' ';
            return 10;
        }
        if (row == 2 && rx >= 7 * kw) return 8;
        if (row < 0 || row > 2) return -1;
        int indent = row == 1 ? kw / 2 : 0;
        int i = (col - indent) / kw;
        String r = ROWS[row];
        return i >= 0 && i < r.length() ? r.charAt(i) : -1;
    }

    @Override
    protected void press(int px, int py) {
        down = true;
        int k = keyAt(px, py);
        if (k >= 0) TextInput.typed(k);
    }

    @Override
    protected void release(int px, int py) {
        down = false;
    }
}
