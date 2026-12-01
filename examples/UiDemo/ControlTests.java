import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;

import tinyjvm.gui.Banner;
import tinyjvm.gui.BottomSheet;
import tinyjvm.gui.Button;
import tinyjvm.gui.Carousel;
import tinyjvm.gui.Checkbox;
import tinyjvm.gui.Chip;
import tinyjvm.gui.Container;
import tinyjvm.gui.Dialog;
import tinyjvm.gui.Drawer;
import tinyjvm.gui.FileDialog;
import tinyjvm.gui.FloatingActionButton;
import tinyjvm.gui.GestureArea;
import tinyjvm.gui.Gui;
import tinyjvm.gui.IconButton;
import tinyjvm.gui.Icons;
import tinyjvm.gui.Keyboard;
import tinyjvm.gui.ListItem;
import tinyjvm.gui.MediaCard;
import tinyjvm.gui.Menu;
import tinyjvm.gui.NavigationBar;
import tinyjvm.gui.NavigationRail;
import tinyjvm.gui.RadioButton;
import tinyjvm.gui.RadioGroup;
import tinyjvm.gui.RadioRow;
import tinyjvm.gui.ScrollContainer;
import tinyjvm.gui.SearchBar;
import tinyjvm.gui.SegmentedButton;
import tinyjvm.gui.SimulatedWifi;
import tinyjvm.gui.Slider;
import tinyjvm.gui.SliderRow;
import tinyjvm.gui.Snackbar;
import tinyjvm.gui.StatusBar;
import tinyjvm.gui.Switch;
import tinyjvm.gui.SwitchRow;
import tinyjvm.gui.TabBar;
import tinyjvm.gui.TextArea;
import tinyjvm.gui.TextField;
import tinyjvm.gui.TextInput;
import tinyjvm.gui.TimeField;
import tinyjvm.gui.TimeKeypad;
import tinyjvm.gui.WifiControl;
import tinyjvm.gui.WifiLoginPage;

// Drives every control of tinyjvm.gui with taps and drags (Gui.tap, drag and hold, routed as touches) and checks
// its state and its listeners. Prints PASS or FAIL per check and a summary. Start it with TJVM_MAIN=ControlTests.
public class ControlTests {
    private static int passed;
    private static int failed;

    private static void check(String name, boolean ok, String detail) {
        if (ok) {
            passed++;
            System.out.println("PASS " + name);
        } else {
            failed++;
            System.out.println("FAIL " + name + ": " + detail);
        }
    }

    private static void check(String name, boolean ok) {
        check(name, ok, "");
    }

    // A screen with the widgets, painted once so that they know where they are.
    private static Container screen(tinyjvm.gui.Widget... widgets) {
        Container root = new Container(0, 0, 240, 320);
        for (tinyjvm.gui.Widget w : widgets) root.add(w);
        Gui.render(root);
        return root;
    }

    public static void main(String[] args) throws Exception {
        actions();
        selection();
        rows();
        text();
        time();
        navigation();
        containment();
        overlays();
        bars();
        gestures();
        fileDialog();
        wifi();
        System.out.println(passed + " passed, " + failed + " failed");
    }

    private static void actions() {
        int[] n = new int[4];
        Button b = new Button("Save", 50, 10, 140, 36);
        b.setOnClick(() -> n[0]++);
        IconButton ib = new IconButton(20, 60, 36, Icons.PLUS, IconButton.FILLED);
        ib.setOnClick(() -> n[1]++);
        FloatingActionButton fab = new FloatingActionButton(150, 250, 80, 56, "+");
        fab.setOnClick(() -> n[2]++);
        Container root = screen(b, ib, fab);
        Gui.tap(root, 120, 28);
        check("Button: a tap clicks", n[0] == 1, "clicks " + n[0]);
        Gui.tap(root, 120, 200);
        check("Button: a tap elsewhere does not", n[0] == 1, "clicks " + n[0]);
        Gui.drag(root, 120, 28, 120, 120, 4);
        check("Button: a touch that leaves it does not click", n[0] == 1, "clicks " + n[0]);
        Gui.tap(root, 38, 78);
        check("IconButton: a tap clicks", n[1] == 1);
        Gui.tap(root, 190, 278);
        check("FloatingActionButton: a tap clicks", n[2] == 1);

        SegmentedButton seg = new SegmentedButton(8, 10, 224, 32);
        seg.addSegment("Day");
        seg.addSegment("Week");
        seg.addSegment("Month");
        int[] segIndex = {-1};
        seg.setListener(i -> segIndex[0] = i);
        root = screen(seg);
        Gui.tap(root, 193, 26);
        check("SegmentedButton: a tap selects the segment", seg.selected() == 2 && segIndex[0] == 2,
                "selected " + seg.selected() + ", listener " + segIndex[0]);

        Chip filter = new Chip(8, 10, "Wi-Fi", true, false);
        Chip action = new Chip(8, 60, "Help", false, false);
        int[] chipClicks = {0};
        action.setOnClick(() -> chipClicks[0]++);
        root = screen(filter, action);
        Gui.tap(root, 20, 26);
        boolean first = filter.isSelected();
        Gui.tap(root, 20, 26);
        check("Chip: a selectable chip toggles", first && !filter.isSelected());
        Gui.tap(root, 20, 76);
        check("Chip: an action chip clicks", chipClicks[0] == 1 && !action.isSelected());
    }

    private static void selection() {
        Checkbox cb = new Checkbox(20, 10, 24, false);
        int[] cbCalls = {0};
        cb.setListener(c -> cbCalls[0]++);
        Container root = screen(cb);
        Gui.tap(root, 32, 22);
        boolean on = cb.isChecked();
        Gui.tap(root, 32, 22);
        check("Checkbox: taps check and uncheck", on && !cb.isChecked() && cbCalls[0] == 2);

        RadioGroup g = new RadioGroup();
        RadioButton r1 = new RadioButton(20, 10, 24, true);
        RadioButton r2 = new RadioButton(60, 10, 24, false);
        g.add(r1);
        g.add(r2);
        int[] gi = {-1};
        g.setListener(i -> gi[0] = i);
        root = screen(r1, r2);
        Gui.tap(root, 72, 22);
        check("RadioButton: a group selects one", !r1.isSelected() && r2.isSelected() && gi[0] == 1);

        Switch sw = new Switch(20, 8, 52, 28, false);
        boolean[] swState = {false};
        sw.setListener(v -> swState[0] = v);
        root = screen(sw);
        Gui.tap(root, 46, 22);
        check("Switch: a tap switches", sw.isOn() && swState[0]);

        Slider s = new Slider(16, 12, 208, 0, 100, 40);
        float[] sv = {-1};
        s.setListener(v -> sv[0] = v);
        root = screen(s);
        Gui.drag(root, 99, 24, 300, 24, 8);
        check("Slider: a drag to the end gives the maximum", s.getValue() > 99 && sv[0] > 99,
                "value " + s.getValue() + ", listener " + sv[0]);
        Gui.drag(root, 220, 24, -50, 24, 8);
        check("Slider: a drag to the start gives the minimum", s.getValue() < 1, "value " + s.getValue());
    }

    private static void rows() {
        SliderRow sr = new SliderRow(8, 6, 224, "Volume", 0, 100, 60);
        Container root = screen(sr);
        Gui.drag(root, 142, 40, 0, 40, 8);
        check("SliderRow: a drag changes the value", sr.getValue() < 60, "value " + sr.getValue());

        SwitchRow row = new SwitchRow(8, 6, 224, "Wi-Fi", true);
        root = screen(row);
        Gui.tap(root, 40, 26);
        check("SwitchRow: a tap on the caption toggles", !row.isOn());

        RadioRow c = new RadioRow(8, 4, 224, "Celsius", true);
        RadioRow f = new RadioRow(8, 48, 224, "Fahrenheit", false);
        RadioGroup g = new RadioGroup();
        g.add(c);
        g.add(f);
        root = screen(c, f);
        Gui.tap(root, 40, 68);
        check("RadioRow: selecting one row deselects the other", f.isSelected() && !c.isSelected(),
                "C " + c.isSelected() + ", F " + f.isSelected());
        Gui.tap(root, 220, 24);
        check("RadioRow: the radio button selects too", c.isSelected() && !f.isSelected());
    }

    // The centers of the keys of a Keyboard at (0, 200, 240, 120).
    private static final int[] KEY_H = {141, 246};
    private static final int[] KEY_I = {176, 218};
    private static final int[] KEY_SHIFT = {20, 274};
    private static final int[] KEY_DEL = {216, 274};
    private static final int[] KEY_MODE = {25, 302};    // ?123 / ABC
    private static final int[] KEY_ENTER = {199, 302};
    private static final int[] KEY_1 = {15, 218};       // in the digits layout

    private static void key(Container root, int[] k) {
        Gui.render(root);
        Gui.tap(root, k[0], k[1]);
    }

    private static void text() {
        Keyboard kb = new Keyboard(0, 200, 240, 120);
        TextInput.useKeyboard(kb);
        TextField tf = new TextField(8, 6, 224, 40, "Name");
        int[] submits = {0};
        tf.setOnSubmit(() -> submits[0]++);
        TextArea ta = new TextArea(8, 54, 224, 64, "Notes");
        SearchBar sb = new SearchBar(8, 126, 224, 40, "Search");
        Container root = screen(tf, ta, sb, kb);
        Gui.tap(root, 100, 26);
        check("TextField: a tap shows the keyboard", kb.isVisible());
        key(root, KEY_H);
        key(root, KEY_I);
        key(root, KEY_SHIFT);
        key(root, KEY_H);
        check("Keyboard: letters, and shift gives one capital", "hiH".equals(tf.getText()), "'" + tf.getText() + "'");
        key(root, KEY_MODE);
        key(root, KEY_1);
        check("Keyboard: ?123 gives the digits", "hiH1".equals(tf.getText()), "'" + tf.getText() + "'");
        key(root, KEY_DEL);
        check("Keyboard: del removes a character", "hiH".equals(tf.getText()), "'" + tf.getText() + "'");
        key(root, KEY_ENTER);
        check("TextField: enter submits", submits[0] == 1);
        Gui.render(root);
        Gui.tap(root, 100, 80);
        key(root, KEY_H);
        check("TextArea: typing goes to the focused input", "h".equals(ta.getText()) && "hiH".equals(tf.getText()),
                "area '" + ta.getText() + "', field '" + tf.getText() + "', keyboard " + kb.isVisible());
        Gui.render(root);
        Gui.tap(root, 100, 146);
        key(root, KEY_I);
        check("SearchBar: typing", "i".equals(sb.getText()), "'" + sb.getText() + "'");
        Gui.render(root);
        Gui.tap(root, 120, 185);
        check("Keyboard: a tap elsewhere hides it", !kb.isVisible());
    }

    // The centers of the keys of a TimeKeypad at (0, 120, 240, 200): 0-8 are "1"-"9", 9 ':', 10 "0", 11 <-, 12 Done.
    private static int[] padKey(int key) {
        if (key == 12) return new int[] {120, 297};
        return new int[] {4 + (key % 3) * 78 + 37, 124 + (key / 3) * 39 + 17};
    }

    private static void time() {
        TimeField tf = new TimeField(8, 6, 140, 60, "Alarm", "e.g. 7:30");
        TimeKeypad pad = new TimeKeypad(0, 120, 240, 200);
        pad.setTarget(tf);
        tf.setOnFocus(() -> pad.setVisible(true));
        int[] submits = {0};
        tf.setOnSubmit(() -> submits[0]++);
        Container root = screen(tf, pad);
        Gui.tap(root, 60, 40);
        check("TimeField: a tap focuses it and shows the keypad", tf.isFocused() && pad.isVisible());
        int[] keys = {6, 2, 10};  // 7, 3, 0
        for (int k : keys) {
            Gui.render(root);
            int[] p = padKey(k);
            Gui.tap(root, p[0], p[1]);
        }
        check("TimeKeypad: 7 3 0 gives 7:30", "7:30".equals(tf.text()) && tf.minutesOfDay() == 450, "'" + tf.text() + "'");
        tf.clear();
        Gui.render(root);
        int[] two = padKey(1);
        Gui.tap(root, two[0], two[1]);
        Gui.render(root);
        int[] six = padKey(5);
        Gui.tap(root, six[0], six[1]);
        check("TimeKeypad: a key that cannot give a time does nothing", "2".equals(tf.text()), "'" + tf.text() + "'");
        Gui.render(root);
        int[] bs = padKey(11);
        Gui.tap(root, bs[0], bs[1]);
        check("TimeKeypad: backspace", tf.isEmpty());
        Gui.render(root);
        int[] done = padKey(12);
        Gui.tap(root, done[0], done[1]);
        check("TimeKeypad: Done submits", submits[0] == 1);
    }

    private static void navigation() {
        TabBar tabs = new TabBar(0, 4, 240, 44);
        tabs.addTab("A");
        tabs.addTab("B");
        tabs.addTab("C");
        int[] ti = {-1};
        tabs.setListener(i -> ti[0] = i);
        Container root = screen(tabs);
        Gui.tap(root, 200, 26);
        check("TabBar: a tap selects the tab", tabs.selected() == 2 && ti[0] == 2);

        NavigationBar bar = new NavigationBar(0, 4, 240, 56);
        bar.addDestination(Icons.MENU, "Home");
        bar.addDestination(Icons.SEARCH, "Search");
        bar.addDestination(Icons.BELL, "Alerts");
        int[] bi = {-1};
        bar.setListener(i -> bi[0] = i);
        root = screen(bar);
        Gui.tap(root, 200, 30);
        check("NavigationBar: a tap selects the destination", bar.selected() == 2 && bi[0] == 2);

        NavigationRail rail = new NavigationRail(0, 0, 72, 240);
        rail.addDestination(Icons.MENU, "Home");
        rail.addDestination(Icons.SEARCH, "Search");
        rail.addDestination(Icons.BELL, "Alerts");
        int[] ri = {-1};
        rail.setListener(i -> ri[0] = i);
        root = screen(rail);
        Gui.tap(root, 36, 200);
        check("NavigationRail: a tap selects the destination", rail.selected() == 2 && ri[0] == 2);
    }

    private static void containment() {
        int[] clicked = {-1};
        ListItem li = new ListItem(0, 4, 240, 56, "Living room");
        li.setOnClick(() -> clicked[0] = 100);
        MediaCard mc = new MediaCard(8, 70, 140, 112, "Sunset", 0xF4A261);
        mc.setOnClick(() -> clicked[0] = 200);
        Container root = screen(li, mc);
        Gui.tap(root, 120, 30);
        check("ListItem: a tap clicks", clicked[0] == 100);
        Gui.tap(root, 70, 120);
        check("MediaCard: a tap clicks", clicked[0] == 200);

        Carousel car = new Carousel(0, 4, 240, 88, 100, 8);
        for (int i = 0; i < 4; i++) {
            final int index = i;
            MediaCard card = new MediaCard(0, 0, 100, 88, "" + i, 0x8ECAE6);
            card.setOnClick(() -> clicked[0] = 300 + index);
            car.add(card);
        }
        int[] ci = {-1};
        car.setListener(i -> ci[0] = i);
        root = screen(car);
        Gui.drag(root, 200, 48, 20, 48, 10);
        check("Carousel: a drag over a card scrolls to a later item", ci[0] > 0 && clicked[0] == 200,
                "index " + ci[0] + ", clicked " + clicked[0]);
        Gui.render(root);
        Gui.tap(root, 50, 48);
        check("Carousel: a tap clicks the card under it", clicked[0] == 300 + ci[0], "clicked " + clicked[0]);

        ScrollContainer sc = new ScrollContainer(0, 0, 240, 120);
        for (int i = 0; i < 8; i++) {
            final int index = i;
            ListItem item = new ListItem(0, i * 44, 240, 44, "Item " + i);
            item.setOnClick(() -> clicked[0] = index);
            sc.add(item);
        }
        root = screen(sc);
        Gui.tap(root, 120, 20);
        check("ScrollContainer: a tap reaches the item", clicked[0] == 0, "item " + clicked[0]);
        clicked[0] = -1;
        Gui.drag(root, 120, 100, 120, 20, 8);
        check("ScrollContainer: a drag scrolls", sc.scrollY() == 80 && clicked[0] == -1,
                "scroll " + sc.scrollY() + ", clicked " + clicked[0]);
        Gui.render(root);
        Gui.tap(root, 120, 10);
        check("ScrollContainer: a tap after scrolling reaches the right item", clicked[0] == 2, "item " + clicked[0]);
        Gui.drag(root, 120, 20, 120, 400, 8);
        check("ScrollContainer: it stops at the top", sc.scrollY() == 0, "scroll " + sc.scrollY());
    }

    private static void overlays() {
        int[] n = new int[8];
        Menu menu = new Menu(40, 8, 160);
        menu.addItem("Copy", () -> n[0]++);
        menu.addItem("Paste", () -> n[1]++);
        menu.setOnScrim(() -> n[2]++);
        menu.show();
        Container root = screen(menu);
        Gui.tap(root, 100, 76);
        check("Menu: a tap on an item runs it and closes the menu", n[1] == 1 && !menu.isVisible());
        menu.clear();
        menu.addAction("Refresh", null, () -> n[3]++);
        menu.show();
        Gui.render(root);
        Gui.tap(root, 100, 36);
        check("Menu: an action keeps the menu open", n[3] == 1 && menu.isVisible());
        Gui.tap(root, 10, 300);
        check("Menu: a tap outside closes it", n[2] == 1 && !menu.isVisible());

        Dialog d = new Dialog(20, 20, 200, 140, "Delete?", "This cannot be undone.");
        Button del = new Button("Delete", 112, 90, 76, 32);
        del.setOnClick(() -> n[4]++);
        d.add(del);
        int[] dialogScrim = {0};
        d.setOnScrim(() -> dialogScrim[0]++);
        d.show();
        root = screen(d);
        Gui.tap(root, 170, 126);
        check("Dialog: its button clicks", n[4] == 1);
        Gui.tap(root, 60, 60);
        check("Dialog: a tap on the panel keeps it", d.isVisible());
        Gui.tap(root, 10, 300);
        check("Dialog: a tap on the scrim hides it", !d.isVisible() && dialogScrim[0] == 1);

        Drawer drawer = new Drawer(0, 0, 180, 320);
        ListItem home = new ListItem(0, 16, 180, 44, "Home");
        home.setOnClick(() -> n[5]++);
        drawer.add(home);
        int[] drawerScrim = {0};
        drawer.setOnScrim(() -> drawerScrim[0]++);
        drawer.show();
        root = screen(drawer);
        Gui.tap(root, 90, 38);
        check("Drawer: an item clicks", n[5] == 1);
        Gui.tap(root, 220, 150);
        check("Drawer: a tap on the scrim hides it", !drawer.isVisible() && drawerScrim[0] == 1);

        BottomSheet sheet = new BottomSheet(0, 160, 240, 160, "Share");
        int[] sheetScrim = {0};
        sheet.setOnScrim(() -> sheetScrim[0]++);
        sheet.show();
        root = screen(sheet);
        Gui.tap(root, 120, 40);
        check("BottomSheet: a tap on the scrim hides it", !sheet.isVisible() && sheetScrim[0] == 1);

        Snackbar snack = new Snackbar(8, 260, 224, 44);
        snack.setOnAction(() -> n[6]++);
        snack.show("Message sent", "Undo");
        root = screen(snack);
        Gui.tap(root, 205, 282);
        check("Snackbar: the action runs and hides it", n[6] == 1 && !snack.isVisible());

        Banner banner = new Banner(0, 0, 240, 92, "Update available.");
        Button update = new Button("Update", 166, 52, 66, 30);
        update.setOnClick(() -> n[7]++);
        banner.add(update);
        root = screen(banner);
        Gui.tap(root, 199, 67);
        check("Banner: its action clicks", n[7] == 1);
    }

    private static void bars() {
        StatusBar bar = new StatusBar(0, 0, 240);
        int[] clicks = {0};
        bar.setOnClick(() -> clicks[0]++);
        Button below = new Button("x", 0, 30, 240, 40);
        int[] belowClicks = {0};
        below.setOnClick(() -> belowClicks[0]++);
        Container root = screen(bar, below);
        Gui.tap(root, 120, 12);
        check("StatusBar: a tap calls the handler", clicks[0] == 1);

        // the overlay (the launcher's home button) gets the touches on it before the screen
        Button home = new Button("home", 0, 30, 60, 40);
        int[] homeClicks = {0};
        home.setOnClick(() -> homeClicks[0]++);
        Gui.setOverlay(home);
        Gui.render(root);
        Gui.tap(root, 30, 50);
        Gui.tap(root, 200, 50);
        Gui.setOverlay(null);
        check("Gui overlay: it takes the touches on it first", homeClicks[0] == 1 && belowClicks[0] == 1,
                "overlay " + homeClicks[0] + ", below " + belowClicks[0]);
    }

    private static void gestures() throws InterruptedException {
        GestureArea area = new GestureArea(0, 40, 240, 200);
        int[] taps = {0};
        int[] longs = {0};
        int[] next = {0};
        int[] prev = {0};
        area.setListener(new GestureArea.Listener() {
            public void tapped(int x, int y) {
                taps[0]++;
            }

            public void swiped(boolean toNext) {
                if (toNext) next[0]++;
                else prev[0]++;
            }

            public void longPressed(int x, int y) {
                longs[0]++;
            }
        });
        Container root = screen(area);
        Gui.tap(root, 120, 140);
        check("GestureArea: a tap", taps[0] == 1);
        Gui.drag(root, 200, 140, 40, 140, 8);
        check("GestureArea: a swipe to the left is next", next[0] == 1 && prev[0] == 0);
        Gui.drag(root, 40, 140, 200, 140, 8);
        check("GestureArea: a swipe to the right is previous", prev[0] == 1);
        Gui.hold(root, 120, 140, 600);
        check("GestureArea: a long press", longs[0] == 1 && taps[0] == 1);
        Gui.drag(root, 120, 60, 130, 220, 8);
        check("GestureArea: a vertical drag is no gesture", taps[0] == 1 && next[0] == 1 && prev[0] == 1);
    }

    private static void fileDialog() throws IOException {
        File dir = new File("ctest-files");
        new File(dir, "sub").mkdirs();
        FileOutputStream out = new FileOutputStream(new File(dir, "a.txt"));
        out.write("hello".getBytes());
        out.close();
        FileDialog fd = new FileDialog(0, 0, 240, 320, "Choose");
        String[] chosen = {null};
        int[] cancels = {0};
        fd.setListener(new FileDialog.Listener() {
            public void selected(String path) {
                chosen[0] = path;
            }

            public void cancelled() {
                cancels[0]++;
            }
        });
        fd.setRoot("ctest-files");
        fd.open("ctest-files");
        Container root = screen(fd);
        Gui.tap(root, 100, 77);  // the first row: sub/
        check("FileDialog: a tap on a folder opens it", fd.directory().endsWith("sub"), fd.directory());
        Gui.render(root);
        Gui.tap(root, 42, 294);  // Up
        check("FileDialog: Up goes to the parent", "ctest-files".equals(fd.directory()), fd.directory());
        Gui.render(root);
        Gui.tap(root, 100, 107);  // the second row: a.txt
        Gui.render(root);
        Gui.tap(root, 196, 294);  // Open
        check("FileDialog: Open passes the selected file", chosen[0] != null && chosen[0].endsWith("a.txt")
                && !fd.isVisible(), "" + chosen[0]);
        fd.open("ctest-files");
        Gui.render(root);
        Gui.tap(root, 119, 294);  // Cancel
        check("FileDialog: Cancel", cancels[0] == 1 && !fd.isVisible());
    }

    private static void wifi() throws InterruptedException {
        SimulatedWifi sim = new SimulatedWifi();
        WifiLoginPage page = new WifiLoginPage(0, 0, 240, 320, sim, null);
        page.onShow();
        Container root = screen(page);
        Gui.tap(root, 210, 72);  // the list button
        for (int i = 0; i < 12; i++) {  // the scans of the simulation (1.2 s each)
            Gui.render(root);
            Thread.sleep(250);
        }
        check("WifiLoginPage: the list has the networks", sim.networks().length >= 3, "" + sim.networks().length);
        // the list: the scan row, then the networks, strongest first (Home, Cafe, Office, ...); Cafe is open
        Gui.tap(root, 120, 128);
        for (int i = 0; i < 10; i++) {
            Gui.render(root);
            Thread.sleep(250);
        }
        check("WifiLoginPage: choosing an open network connects", sim.state() == WifiControl.CONNECTED
                && "Cafe".equals(sim.ssid()), sim.ssid() + " " + sim.state());
    }
}
