package tinyjvm.gui;

// A small tile with one value: a caption at the top, the value in an accent color and an optional unit or
// sub text below - for dashboards. The value takes the largest font that fits. Outlined, or tonal (filled,
// e.g. inside a Card).
//
//   StatTile rate = new StatTile(8, 44, 72, 50, "RATE", "s/day");
//   rate.setValue("+4.2");
public class StatTile extends Widget {
    private String caption;
    private String value = "--";
    private String sub;
    private int accent = Colors.PRIMARY;
    private boolean tonal;

    public StatTile(int x, int y, int width, int height, String caption, String sub) {
        super(x, y, width, height);
        this.caption = caption;
        this.sub = sub == null ? "" : sub;
    }

    public void setCaption(String caption) {
        this.caption = caption;
    }

    public void setValue(String value) {
        this.value = value;
    }

    public String value() {
        return value;
    }

    public void setSub(String sub) {
        this.sub = sub == null ? "" : sub;
    }

    public void setAccent(int rgb) {
        accent = rgb;
    }

    // Filled with the surface variant color instead of outlined.
    public void setTonal(boolean tonal) {
        this.tonal = tonal;
    }

    @Override
    protected void paint(int ox, int oy) {
        absX = ox + x;
        absY = oy + y;
        int bg = tonal ? Colors.SURFACE_VARIANT : Colors.SURFACE;
        if (tonal) {
            Canvas.fillRoundRect(absX, absY, width, height, 12, bg);
        } else {
            Canvas.fillRoundRect(absX, absY, width, height, 12, Colors.OUTLINE_VARIANT);
            Canvas.fillRoundRect(absX + 1, absY + 1, width - 2, height - 2, 11, bg);
        }
        int tx = absX + 6;
        int small = Canvas.textHeight(Canvas.BODY);
        Canvas.text(Canvas.BODY, caption, tx, absY + 4, Colors.ON_SURFACE_VARIANT);
        // the title font when the value fits, in width and between the caption and the sub text
        int needed = 4 + small + 2 + Canvas.textHeight(Canvas.TITLE) + (sub.isEmpty() ? 0 : small) + 4;
        int font = Canvas.textWidth(Canvas.TITLE, value) <= width - 10 && needed <= height ? Canvas.TITLE : Canvas.BODY;
        int valueY = sub.isEmpty() ? absY + height - 5 - Canvas.textHeight(font) : absY + 4 + small + 2;
        Canvas.text(font, value, tx, valueY, accent);
        if (!sub.isEmpty()) Canvas.text(Canvas.BODY, sub, tx, absY + height - 4 - small, Colors.ON_SURFACE_VARIANT);
    }
}
