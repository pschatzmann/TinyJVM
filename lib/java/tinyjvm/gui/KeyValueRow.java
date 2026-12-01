package tinyjvm.gui;

// A row of a details page: the key at the left, the value at the right (e.g. "IP address   192.168.1.37").
public class KeyValueRow extends Widget {
    private String key;
    private String value;
    private int valueColor = Colors.ON_SURFACE;

    public KeyValueRow(int x, int y, int width, String key, String value) {
        super(x, y, width, 18);
        this.key = key;
        this.value = value == null ? "" : value;
    }

    public void setKey(String key) {
        this.key = key;
    }

    public void setValue(String value) {
        this.value = value == null ? "" : value;
    }

    public String value() {
        return value;
    }

    public void setValueColor(int rgb) {
        valueColor = rgb;
    }

    @Override
    protected void paint(int ox, int oy) {
        absX = ox + x;
        absY = oy + y;
        int ty = absY + (height - Canvas.textHeight(Canvas.BODY)) / 2;
        Canvas.text(Canvas.BODY, key, absX, ty, Colors.ON_SURFACE_VARIANT);
        Canvas.text(Canvas.BODY, value, absX + width - Canvas.textWidth(Canvas.BODY, value), ty, valueColor);
    }
}
