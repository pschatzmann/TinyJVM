package tinyjvm.gui;

// The WiFi in a status bar: the filled fan showing 0-4 bars of strength, dimmed with a small cross while not
// connected.
public class StatusWifi extends StatusBarItem {
    private boolean connected;
    private int strength;

    public void setConnected(boolean connected) {
        this.connected = connected;
    }

    public boolean isConnected() {
        return connected;
    }

    // The strength in bars, 0-4.
    public void setStrength(int bars) {
        strength = Math.max(0, Math.min(4, bars));
    }

    // The strength from a signal level in dBm (e.g. the RSSI of the connection).
    public void setRssi(int dbm) {
        setStrength(dbm >= -55 ? 4 : dbm >= -67 ? 3 : dbm >= -75 ? 2 : dbm >= -85 ? 1 : 0);
    }

    @Override
    protected int measureWidth(int height) {
        return height * 14 / 10;
    }

    @Override
    protected void draw(int x, int y, int width, int height, int fg, int bg) {
        int dim = Colors.blend(fg, bg, 0.65f);
        Icons.wifiStrength(x, y, width, height, connected ? strength : 0, fg, dim);
        if (!connected) {
            int s = height * 4 / 10;
            Icons.draw(Icons.CLOSE, x + width - s - s / 4, y + height - s - s / 4, s + s / 2, s + s / 2, fg, 1);
        }
    }
}
