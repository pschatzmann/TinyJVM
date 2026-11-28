package tinyjvm.gui;

// The WiFi of a device as WifiLoginPage uses it. The calls return at once: the scan and the connection run
// in the background, and the page polls them. Implementations: SimulatedWifi (desktop, tests), or a class
// over the device's WiFi.
public abstract class WifiControl {
    public static final int DISCONNECTED = 0;
    public static final int CONNECTING = 1;
    public static final int CONNECTED = 2;
    public static final int FAILED = 3;

    // Starts a scan of the networks in the background.
    public abstract void startScan();

    // The networks of a finished scan, once: returns them when the scan has finished, and null while it runs
    // or when the result was already taken.
    public abstract WifiNetwork[] scanResult();

    // Connects in the background. The state becomes CONNECTED or FAILED when it is done.
    public abstract void connect(String ssid, String password);

    public abstract void disconnect();

    public abstract int state();

    // The network that is connected or being connected to.
    public abstract String ssid();

    // The IP address while connected.
    public abstract String ip();
}
