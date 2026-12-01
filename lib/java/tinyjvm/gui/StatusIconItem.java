package tinyjvm.gui;

// A status bar item with an optional icon (a name of Icons) and optional text, e.g. a bell and "3 new".
public class StatusIconItem extends StatusBarItem {
    private static final int GAP = 3;

    private String icon;
    private String text;
    private boolean hasColor;
    private int color;

    public StatusIconItem(String icon, String text) {
        this.icon = icon;
        this.text = text == null ? "" : text;
    }

    public void setIcon(String icon) {
        this.icon = icon;
    }

    public void setText(String text) {
        this.text = text == null ? "" : text;
    }

    public String text() {
        return text;
    }

    // Draws the item in this color instead of the bar's (e.g. a red warning).
    public void setColor(int rgb) {
        hasColor = true;
        color = rgb;
    }

    public void clearColor() {
        hasColor = false;
    }

    @Override
    protected int measureWidth(int height) {
        int w = icon != null ? height : 0;
        if (!text.isEmpty()) w += (w > 0 ? GAP : 0) + Canvas.textWidth(Canvas.BODY, text);
        return w;
    }

    @Override
    protected void draw(int x, int y, int width, int height, int fg, int bg) {
        int c = hasColor ? color : fg;
        if (icon != null) {
            Icons.draw(icon, x, y, height, height, c, 1);
            x += height + GAP;
        }
        if (!text.isEmpty()) textCentered(text, x, y, height, c);
    }
}
