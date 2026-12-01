package tinyjvm.gui;

// A setting row: a caption on the left and a radio button on the right. A tap anywhere on the row selects it.
// Rows that belong together are added to a RadioGroup (RadioGroup.add(RadioRow)), so that selecting one
// deselects the others.
public class RadioRow extends Container {
    private final RadioButton radio;
    private boolean down;

    public RadioRow(int x, int y, int width, String caption, boolean selected) {
        super(x, y, width, 40);
        add(new Label(caption, Canvas.BODY, 8, 10, width - 48, 20));
        radio = new RadioButton(width - 32, 8, 24, selected);
        add(radio);
    }

    public boolean isSelected() {
        return radio.isSelected();
    }

    public void setSelected(boolean selected) {
        radio.setSelected(selected);
    }

    // Called when a tap selects the row. In a RadioGroup, use the group's listener instead: the group sets this.
    public void setOnSelected(Runnable handler) {
        radio.setOnSelected(handler);
    }

    // The radio button of the row (for a RadioGroup).
    RadioButton button() {
        return radio;
    }

    @Override
    Widget hit(int ox, int oy, int px, int py) {
        return super.hit(ox, oy, px, py) != null ? this : null;  // the whole row is the target of a tap
    }

    @Override
    protected void press(int px, int py) {
        down = true;
    }

    @Override
    protected void release(int px, int py) {
        if (down && containsLastPaint(px, py)) radio.select();
        down = false;
    }
}
