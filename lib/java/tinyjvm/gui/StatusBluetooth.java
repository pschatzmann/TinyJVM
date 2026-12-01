package tinyjvm.gui;

// Bluetooth in a status bar. Hide it (setVisible(false)) while Bluetooth is off; setConnected(true) adds the dots
// of a connected device.
public class StatusBluetooth extends StatusBarItem {
    private boolean connected;

    public void setConnected(boolean connected) {
        this.connected = connected;
    }

    public boolean isConnected() {
        return connected;
    }

    @Override
    protected int measureWidth(int height) {
        return connected ? height * 12 / 10 : height * 6 / 10 + 1;
    }

    @Override
    protected void draw(int x, int y, int width, int height, int fg, int bg) {
        Icons.bluetooth(x, y, width, height, fg, 1, connected);
    }
}
