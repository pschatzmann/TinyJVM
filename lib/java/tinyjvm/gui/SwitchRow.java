package tinyjvm.gui;

// A setting row: a caption on the left and a switch on the right. A tap anywhere on the row toggles it.
public class SwitchRow extends Container {
    private final Switch sw;
    private boolean down;

    public SwitchRow(int x, int y, int width, String caption, boolean on) {
        super(x, y, width, 40);
        add(new Label(caption, Canvas.BODY, 8, 10, width - 80, 20));
        sw = new Switch(width - 64, 6, 56, 28, on);
        add(sw);
    }

    public boolean isOn() {
        return sw.isOn();
    }

    public void setOn(boolean on) {
        sw.setOn(on);
    }

    public void setListener(Switch.Listener listener) {
        sw.setListener(listener);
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
        if (down && containsLastPaint(px, py)) sw.toggle();
        down = false;
    }
}
