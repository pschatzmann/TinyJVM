package tinyjvm.gui;

// A radio button. A tap selects it; a RadioGroup deselects the others.
public class RadioButton extends Widget {
    private static final int BORDER = 0x6750A4;
    private static final int DOT = 0x6750A4;

    private boolean selected;
    private Runnable onSelected;
    private boolean down;

    public RadioButton(int x, int y, int size, boolean selected) {
        super(x, y, size, size);
        this.selected = selected;
    }

    public boolean isSelected() {
        return selected;
    }

    public void setSelected(boolean selected) {
        this.selected = selected;
    }

    public void setOnSelected(Runnable handler) {
        onSelected = handler;
    }

    @Override
    protected void paint(int ox, int oy) {
        absX = ox + x;
        absY = oy + y;
        Canvas.fillRoundRect(absX, absY, width, height, width / 2, BORDER);
        Canvas.fillRoundRect(absX + 2, absY + 2, width - 4, height - 4, (width - 4) / 2, 0xFEF7FF);
        if (selected) {
            int d = width / 2;
            Canvas.fillRoundRect(absX + (width - d) / 2, absY + (height - d) / 2, d, d, d / 2, DOT);
        }
    }

    @Override
    protected void press(int px, int py) {
        down = true;
    }

    @Override
    protected void release(int px, int py) {
        boolean tapped = down && containsLastPaint(px, py);
        down = false;
        if (tapped) select();
    }

    // What a tap does: selects the button and calls the handler, unless it is selected already.
    void select() {
        if (selected) return;
        selected = true;
        if (onSelected != null) onSelected.run();
    }
}
