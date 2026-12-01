package tinyjvm.gui;

// The battery in a status bar: an upright battery filled to the level, with a bolt while charging and an optional
// "85%" before it. At or below the low level (default 15%) and not charging, the fill is red.
public class StatusBattery extends StatusBarItem {
    private static final int GAP = 3;

    private int level = 100;
    private int lowLevel = 15;
    private boolean charging;
    private boolean showPercent;

    // The charge level, 0-100.
    public void setLevel(int percent) {
        level = Math.max(0, Math.min(100, percent));
    }

    public int level() {
        return level;
    }

    public void setCharging(boolean charging) {
        this.charging = charging;
    }

    public void setShowPercent(boolean show) {
        showPercent = show;
    }

    public void setLowLevel(int percent) {
        lowLevel = percent;
    }

    private static int glyphWidth(int height) {
        return Math.max(5, height * 55 / 100);
    }

    @Override
    protected int measureWidth(int height) {
        int w = glyphWidth(height);
        if (showPercent) w += GAP + Canvas.textWidth(Canvas.BODY, level + "%");
        return w;
    }

    @Override
    protected void draw(int x, int y, int width, int height, int fg, int bg) {
        if (showPercent) {
            String text = level + "%";
            textCentered(text, x, y, height, fg);
            x += Canvas.textWidth(Canvas.BODY, text) + GAP;
        }
        boolean low = !charging && level <= lowLevel;
        Icons.battery(x, y, glyphWidth(height), height, level, fg, low ? Colors.ERROR : fg, bg, charging);
    }
}
