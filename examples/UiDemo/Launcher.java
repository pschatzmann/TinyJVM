import tinyjvm.gui.AppBar;
import tinyjvm.gui.Button;
import tinyjvm.gui.Container;
import tinyjvm.gui.Gui;
import tinyjvm.gui.IconButton;
import tinyjvm.gui.StatusBar;
import tinyjvm.gui.WifiControl;
import tinyjvm.gui.WifiNetwork;

// The menu of the demos of this folder. A button starts the main() of a demo: while the frame loop runs,
// the demo's Gui.run() only replaces the screen and returns (see Gui), so the launcher then shows a home
// button over the demo's screens (Gui.setOverlay), in the top right corner of its app bar, which comes back here.
public class Launcher {
    private static final String[] TITLES = {"Demo", "Showcase", "Showcase 2", "Showcase 3", "Text input", "WiFi", "Files",
        "Elements"};
    private static Container menu;

    // Starts demo `index` (an entry of TITLES).
    static void start(int index) throws InterruptedException {
        switch (index) {
            case 0: Demo.main(null); break;
            case 1: Showcase.main(null); break;
            case 2: Showcase2.main(null); break;
            case 3: Showcase3.main(null); break;
            case 4: Showcase4.main(null); break;
            case 5: WifiDemo.main(null); break;
            case 6: FileDemo.main(null); break;
            default: Elements.main(null); break;
        }
        // over every screen of the demo (a demo may change its screens), until it goes back to the menu
        IconButton home = new IconButton(204, 2, 32, "close", IconButton.STANDARD);
        home.setOnClick(new Runnable() {
            public void run() {
                Gui.setOverlay(null);
                Gui.show(menu);
            }
        });
        Gui.setOverlay(home);
    }

    // The status bar of the menu: the time and the WiFi of the demos (WifiDemo), read in every frame. The board has
    // no battery or Bluetooth to show; the time shows "--:--" until the clock is set.
    static final class LiveStatusBar extends StatusBar {
        LiveStatusBar() {
            super(0, 0, 240);
            battery().setVisible(false);
            bluetooth().setVisible(false);
            clock().setPlaceholder("--:--");
        }

        @Override
        protected void paint(int ox, int oy) {
            WifiControl w = WifiDemo.wifi();
            boolean connected = w.state() == WifiControl.CONNECTED;
            wifi().setConnected(connected);
            if (connected) wifi().setStrength(strength(w));
            super.paint(ox, oy);
        }

        // The bars of the connected network, from the last scan (4 when it is not in the list).
        private static int strength(WifiControl w) {
            for (WifiNetwork n : w.networks()) {
                if (n.ssid.equals(w.ssid())) return n.bars();
            }
            return 4;
        }
    }

    public static void main(String[] args) throws InterruptedException {
        menu = new Container(0, 0, 240, 320);
        menu.add(new LiveStatusBar());
        menu.add(new AppBar(0, StatusBar.HEIGHT, 240, 36, "TinyJVM demos"));
        for (int i = 0; i < TITLES.length; i++) {
            final int index = i;
            Button b = new Button(TITLES[i], 20, 64 + i * 31, 200, 27);
            b.setOnClick(new Runnable() {
                public void run() {
                    try {
                        start(index);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                }
            });
            menu.add(b);
        }
        System.out.println("launcher: starting the frame loop");
        Gui.run(menu);
    }
}
