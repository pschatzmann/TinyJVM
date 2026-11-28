package tinyjvm.gui;

// WiFi selection and login: the state of the connection, the SSID with a button that opens the list of the
// scanned networks, the password (masked, with "Show password"), Connect (Disconnect while connected) and
// Cancel (leaves the page without connecting). Once the connection works, the page shows "Connected" for a
// moment and then calls onDone.
//
// The page polls the WiFi while it is painted (every 250 ms), so it needs no thread of its own.
public class WifiLoginPage extends Container {
    private static final long POLL_MILLIS = 250;
    private static final long DONE_MILLIS = 1500;
    private static final String SCAN_AGAIN = "Scan again";

    private final WifiControl wifi;
    private final Runnable onDone;
    private final Label status;
    private final TextField ssid;
    private final TextField password;
    private final Button connect;
    private final Button cancel;
    private final Menu popup;

    private WifiNetwork[] networks = new WifiNetwork[0];
    private boolean scanning;
    private boolean popupOpen;
    private int lastState = WifiControl.DISCONNECTED;
    private long lastPoll;
    private long doneAt;

    public WifiLoginPage(int x, int y, int width, int height, WifiControl wifi, Runnable onDone) {
        super(x, y, width, height);
        this.wifi = wifi;
        this.onDone = onDone;

        final int m = 8;
        final int w = width - 2 * m;
        final int half = (w - 8) / 2;
        add(new Label("WiFi", Canvas.TITLE, m, 6, w, 18));
        status = new Label("", Canvas.BODY, m, 28, w, 16);
        add(status);

        ssid = new TextField(m, 50, w - 44, 44, "Network (SSID)");
        add(ssid);
        IconButton list = new IconButton(m + w - 40, 54, 36, "menu", IconButton.STANDARD);
        list.setOnClick(new Runnable() {
            public void run() {
                showNetworks();
            }
        });
        add(list);

        password = new TextField(m, 100, w, 44, "Password");
        password.setPassword(true);
        password.setOnSubmit(new Runnable() {
            public void run() {
                connectFromFields();  // Enter on the keyboard connects
            }
        });
        add(password);
        SwitchRow showPassword = new SwitchRow(m, 150, w, "Show password", false);
        showPassword.setListener(new Switch.Listener() {
            public void changed(boolean on) {
                password.setPassword(!on);
            }
        });
        add(showPassword);

        connect = new Button("Connect", m, 196, half, 32);
        connect.setOnClick(new Runnable() {
            public void run() {
                if (wifi.state() == WifiControl.CONNECTED) {
                    disconnect();
                } else {
                    connectFromFields();
                }
            }
        });
        add(connect);
        cancel = new Button("Cancel", m + half + 8, 196, half, 32);
        cancel.setOnClick(new Runnable() {
            public void run() {
                TextInput.unfocus();
                if (WifiLoginPage.this.onDone != null) WifiLoginPage.this.onDone.run();
            }
        });
        add(cancel);

        // the pop-up list of the networks: added last, so that it is on top
        popup = new Menu(12, 20, width - 24);
        popup.setOnScrim(new Runnable() {
            public void run() {
                popupOpen = false;
            }
        });
        add(popup);
    }

    // The page is shown: take the SSID of the connection and scan once if there are no networks yet.
    public void onShow() {
        if (ssid.getText().isEmpty()) ssid.setText(wifi.ssid());
        lastState = wifi.state();
        doneAt = 0;
        if (networks.length == 0) startScan();
        refresh();
    }

    // The page is hidden: hide the keyboard and the list.
    public void onHide() {
        TextInput.unfocus();
        popup.setVisible(false);
        popupOpen = false;
        doneAt = 0;
    }

    @Override
    protected void paint(int ox, int oy) {
        poll();
        super.paint(ox, oy);
    }

    private void poll() {
        long now = System.currentTimeMillis();
        if (now - lastPoll < POLL_MILLIS) return;
        lastPoll = now;
        boolean changed = false;
        if (scanning) {
            WifiNetwork[] found = wifi.scanResult();
            if (found != null) {
                networks = found;
                scanning = false;
                if (popupOpen) fillPopup();
                changed = true;
            }
        }
        int state = wifi.state();
        if (state != lastState) {
            // a new connection: show "Connected" briefly, then leave the page
            if (state == WifiControl.CONNECTED) doneAt = now + DONE_MILLIS;
            lastState = state;
            changed = true;
        }
        if (doneAt != 0 && now >= doneAt) {
            doneAt = 0;
            if (onDone != null) onDone.run();
        }
        if (changed) refresh();
    }

    private void startScan() {
        if (scanning) return;
        wifi.startScan();
        scanning = true;
        refresh();
    }

    private void showNetworks() {
        if (networks.length == 0 && !scanning) startScan();
        TextInput.unfocus();
        fillPopup();
        popup.show();
        popupOpen = true;
    }

    // Fills the list with the networks of the last scan, and the item that scans again.
    private void fillPopup() {
        popup.clear();
        final String current = wifi.state() == WifiControl.CONNECTED ? wifi.ssid() : "";
        for (int i = 0; i < networks.length; i++) {
            final WifiNetwork n = networks[i];
            String label = (n.ssid.equals(current) ? "* " : "") + n.ssid + (n.secure ? "  secured" : "  open")
                    + "  " + n.bars() + "/4";
            popup.addItem(label, new Menu.Item() {
                public void run() {
                    select(n);
                }
            });
        }
        String again = scanning ? "Scanning ..." : networks.length == 0 ? "No networks - scan again" : SCAN_AGAIN;
        popup.addItem(again, new Menu.Item() {
            public void run() {
                startScan();
            }
        });
    }

    private void select(WifiNetwork n) {
        popupOpen = false;
        ssid.setText(n.ssid);
        password.setText("");
        if (n.secure) {
            password.focus();  // the keyboard is for the password
        } else {
            connectFromFields();
        }
    }

    private void connectFromFields() {
        if (ssid.getText().isEmpty()) return;
        TextInput.unfocus();
        wifi.connect(ssid.getText(), password.getText());
        lastState = WifiControl.CONNECTING;
        refresh();
    }

    private void disconnect() {
        TextInput.unfocus();
        wifi.disconnect();
        lastState = wifi.state();  // not a new connection: the page stays
        doneAt = 0;
        refresh();
    }

    private void refresh() {
        String name = wifi.ssid();
        switch (wifi.state()) {
            case WifiControl.CONNECTED:
                status.setText("Connected to " + name + " (" + wifi.ip() + ")");
                break;
            case WifiControl.CONNECTING:
                status.setText("Connecting to " + name + " ...");
                break;
            case WifiControl.FAILED:
                status.setText("Could not connect to " + name + ": check the password");
                break;
            default:
                status.setText(scanning ? "Not connected - scanning for networks ..."
                                        : "Not connected: select a network");
                break;
        }
        connect.setLabel(wifi.state() == WifiControl.CONNECTED ? "Disconnect" : "Connect");
    }
}
