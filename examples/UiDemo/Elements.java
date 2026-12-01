import java.util.ArrayList;

import tinyjvm.gui.AnchorLayout;
import tinyjvm.gui.AppBar;
import tinyjvm.gui.Badge;
import tinyjvm.gui.Banner;
import tinyjvm.gui.BottomSheet;
import tinyjvm.gui.Bounds;
import tinyjvm.gui.Button;
import tinyjvm.gui.Canvas;
import tinyjvm.gui.Card;
import tinyjvm.gui.Carousel;
import tinyjvm.gui.Checkbox;
import tinyjvm.gui.Chip;
import tinyjvm.gui.CircularProgressIndicator;
import tinyjvm.gui.Colors;
import tinyjvm.gui.Container;
import tinyjvm.gui.Dialog;
import tinyjvm.gui.Divider;
import tinyjvm.gui.Drawer;
import tinyjvm.gui.FileDialog;
import tinyjvm.gui.FloatingActionButton;
import tinyjvm.gui.FlowLayout;
import tinyjvm.gui.GestureArea;
import tinyjvm.gui.GridLayout;
import tinyjvm.gui.Gui;
import tinyjvm.gui.IconButton;
import tinyjvm.gui.Icons;
import tinyjvm.gui.Keyboard;
import tinyjvm.gui.KeyValueRow;
import tinyjvm.gui.Label;
import tinyjvm.gui.LinearLayout;
import tinyjvm.gui.LinearProgressIndicator;
import tinyjvm.gui.LineChart;
import tinyjvm.gui.ListItem;
import tinyjvm.gui.MediaCard;
import tinyjvm.gui.Menu;
import tinyjvm.gui.NavigationBar;
import tinyjvm.gui.NavigationRail;
import tinyjvm.gui.RadialLayout;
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
import tinyjvm.gui.SplitLayout;
import tinyjvm.gui.StackLayout;
import tinyjvm.gui.StatTile;
import tinyjvm.gui.StatusBar;
import tinyjvm.gui.StatusIconItem;
import tinyjvm.gui.Switch;
import tinyjvm.gui.SwitchRow;
import tinyjvm.gui.TabBar;
import tinyjvm.gui.TableLayout;
import tinyjvm.gui.TextArea;
import tinyjvm.gui.TextBlock;
import tinyjvm.gui.TextField;
import tinyjvm.gui.TimeField;
import tinyjvm.gui.TimeKeypad;
import tinyjvm.gui.Tooltip;
import tinyjvm.gui.Widget;
import tinyjvm.gui.WifiLoginPage;

// Every element of tinyjvm.gui on a page of its own: the widgets, the icons and the layouts. Swipe or tap < and >
// to go through them. ElementShots saves a picture of each page (the pictures of the wiki).
public class Elements {
    // Places the element of a page in its area (240 pixels wide, `height` high, at 0, 0).
    interface Builder {
        void build(Container area);
    }

    // One page: the element's name, its group, what it is, and the height of its area.
    static final class Page {
        final String name;
        final String group;
        final String about;
        final int height;
        final Builder builder;

        Page(String name, String group, String about, int height, Builder builder) {
            this.name = name;
            this.group = group;
            this.about = about;
            this.height = height;
            this.builder = builder;
        }

        // The file name of its picture: "Button" gives "button", "IconButton" "icon-button".
        String slug() {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < name.length(); i++) {
                char c = name.charAt(i);
                if (c == ' ') {
                    sb.append('-');
                } else if (Character.isUpperCase(c)) {
                    if (i > 0 && name.charAt(i - 1) != ' ') sb.append('-');
                    sb.append(Character.toLowerCase(c));
                } else {
                    sb.append(c);
                }
            }
            return sb.toString();
        }
    }

    // A colored box with a text, to show where a layout puts its rectangles.
    static final class Box extends Widget {
        private final String text;
        private final int color;

        Box(Bounds b, String text, int color) {
            super(b.x, b.y, b.width, b.height);
            this.text = text;
            this.color = color;
        }

        @Override
        protected void paint(int ox, int oy) {
            absX = ox + x;
            absY = oy + y;
            Canvas.fillRoundRect(absX, absY, width, height, 6, color);
            int tw = Canvas.textWidth(Canvas.BODY, text);
            Canvas.text(Canvas.BODY, text, absX + (width - tw) / 2, absY + (height - Canvas.textHeight(Canvas.BODY)) / 2,
                    Colors.ON_SURFACE);
        }
    }

    // The icons of Icons with their names, and the value indicators.
    static final class IconSheet extends Widget {
        IconSheet(int x, int y, int width, int height) {
            super(x, y, width, height);
        }

        @Override
        protected void paint(int ox, int oy) {
            absX = ox + x;
            absY = oy + y;
            GridLayout grid = new GridLayout(new Bounds(absX, absY, width, height), 74, 42, 4);
            int i = 0;
            for (String name : Icons.NAMES) {
                Bounds c = grid.cellRect(i++);
                Icons.draw(name, c.centerX() - 10, c.y + 2, 20, 20, Colors.ON_SURFACE, 2);
                label(name, c);
            }
            Bounds c = grid.cellRect(i++);
            Icons.signalBars(c.centerX() - 10, c.y + 4, 20, 16, 3, Colors.ON_SURFACE, Colors.OUTLINE_VARIANT);
            label("signalBars", c);
            c = grid.cellRect(i++);
            Icons.wifiStrength(c.centerX() - 12, c.y + 2, 24, 18, 3, Colors.ON_SURFACE, Colors.OUTLINE_VARIANT);
            label("wifiStrength", c);
            c = grid.cellRect(i);
            Icons.battery(c.centerX() - 10, c.y + 2, 20, 20, 70, Colors.ON_SURFACE, Colors.ON_SURFACE, Colors.SURFACE, true);
            label("battery", c);
        }

        private static void label(String text, Bounds c) {
            int tw = Canvas.textWidth(Canvas.BODY, text);
            Canvas.text(Canvas.BODY, text, c.centerX() - tw / 2, c.y + 26, Colors.ON_SURFACE_VARIANT);
        }
    }

    private static final int A = 0xD0BCFF;  // box colors of the layout pages
    private static final int B = 0xEADDFF;
    private static final int C = 0xE8DEF8;

    static ArrayList<Page> pages() {
        ArrayList<Page> p = new ArrayList<Page>();
        // ---- actions
        p.add(new Page("Button", "Actions", "A filled button with a text; the click handler runs when the touch ends on it.", 56,
            a -> a.add(new Button("Save", 50, 10, 140, 36))));
        p.add(new Page("IconButton", "Actions", "A round button with an icon of Icons, standard, filled or tonal.", 56, a -> {
            a.add(new IconButton(20, 10, 36, Icons.PLUS, IconButton.FILLED));
            a.add(new IconButton(68, 10, 36, Icons.MINUS, IconButton.TONAL));
            a.add(new IconButton(116, 10, 36, Icons.SEARCH, IconButton.STANDARD));
            a.add(new IconButton(164, 10, 36, Icons.BELL, IconButton.STANDARD));
        }));
        p.add(new Page("FloatingActionButton", "Actions", "The main action of a screen, floating over the content.", 72,
            a -> a.add(new FloatingActionButton(70, 8, 100, 56, "+ New"))));
        p.add(new Page("SegmentedButton", "Actions", "Connected segments of which one is selected.", 52, a -> {
            SegmentedButton s = new SegmentedButton(8, 10, 224, 32);
            s.addSegment("Day");
            s.addSegment("Week");
            s.addSegment("Month");
            s.setSelected(1);
            a.add(s);
        }));
        p.add(new Page("Chip", "Actions", "A compact action or filter; a selectable chip toggles.", 52, a -> {
            a.add(new Chip(8, 10, "Wi-Fi", true, true));
            a.add(new Chip(80, 10, "Bluetooth", true, false));
            a.add(new Chip(170, 10, "Help", false, false));
        }));
        // ---- selection
        p.add(new Page("Checkbox", "Selection", "A box that is checked or not.", 44, a -> {
            a.add(new Checkbox(20, 10, 24, true));
            a.add(new Checkbox(60, 10, 24, false));
        }));
        p.add(new Page("RadioButton", "Selection", "One choice of a group (RadioGroup selects one at a time).", 44, a -> {
            RadioGroup g = new RadioGroup();
            RadioButton r1 = new RadioButton(20, 10, 24, true);
            RadioButton r2 = new RadioButton(60, 10, 24, false);
            g.add(r1);
            g.add(r2);
            a.add(r1);
            a.add(r2);
        }));
        p.add(new Page("Switch", "Selection", "An on/off switch.", 44, a -> {
            a.add(new Switch(20, 8, 52, 28, true));
            a.add(new Switch(90, 8, 52, 28, false));
        }));
        p.add(new Page("Slider", "Selection", "A value between a minimum and a maximum, set by dragging.", 44,
            a -> a.add(new Slider(16, 12, 208, 0, 100, 40))));
        // ---- rows
        p.add(new Page("SliderRow", "Rows", "A caption and its value, with a slider below.", 56,
            a -> a.add(new SliderRow(8, 6, 224, "Volume", 0, 100, 60))));
        p.add(new Page("SwitchRow", "Rows", "A caption with a switch at the right; a tap on the row toggles it.", 44,
            a -> a.add(new SwitchRow(8, 6, 224, "Wi-Fi", true))));
        p.add(new Page("RadioRow", "Rows", "A radio button with a caption; a tap on the row selects it (the rows of a "
                + "RadioGroup select one at a time).", 64, a -> {
            RadioRow c = new RadioRow(8, 4, 224, "Celsius", true);
            RadioRow f = new RadioRow(8, 32, 224, "Fahrenheit", false);
            RadioGroup g = new RadioGroup();
            g.add(c);
            g.add(f);
            a.add(c);
            a.add(f);
        }));
        p.add(new Page("KeyValueRow", "Rows", "A key at the left, its value at the right: a line of a details page.", 64, a -> {
            a.add(new KeyValueRow(8, 6, 224, "IP address", "192.168.1.37"));
            a.add(new KeyValueRow(8, 24, 224, "Signal", "-48 dBm"));
            KeyValueRow r = new KeyValueRow(8, 42, 224, "State", "Connected");
            r.setValueColor(Colors.PRIMARY);
            a.add(r);
        }));
        // ---- text
        p.add(new Page("Label", "Text", "One line of text in the body, title or headline font.", 64, a -> {
            a.add(new Label("Headline", Canvas.HEADLINE, 8, 0, 224, 36));
            a.add(new Label("Title text", Canvas.TITLE, 8, 38, 224, 20));
        }));
        p.add(new Page("TextBlock", "Text", "Text over several lines, wrapped at the spaces; heightFor() gives its height.", 76,
            a -> a.add(new TextBlock(8, 8, 224, 64,
                "TextBlock wraps a long text at word boundaries, so a note or a message fits the width of the screen."))));
        p.add(new Page("TextField", "Text", "A one-line text input, typed with the on-screen keyboard; optionally masked.", 104, a -> {
            a.add(new TextField(8, 6, 224, 40, "Name"));
            TextField pw = new TextField(8, 54, 224, 40, "Password");
            pw.setPassword(true);
            pw.setText("secret");
            a.add(pw);
        }));
        p.add(new Page("TextArea", "Text", "A text input over several lines.", 76,
            a -> a.add(new TextArea(8, 6, 224, 64, "Notes"))));
        p.add(new Page("SearchBar", "Text", "A rounded text input for a search.", 52,
            a -> a.add(new SearchBar(8, 6, 224, 40, "Search"))));
        p.add(new Page("TimeField", "Text", "The entry of a time of day; only times that can be valid are accepted.", 72, a -> {
            TimeField t = new TimeField(8, 6, 140, 60, "Alarm", "e.g. 7:30");
            t.setTime(7, 30);
            a.add(t);
        }));
        p.add(new Page("TimeKeypad", "Text", "The keypad of a TimeField; keys that cannot give a valid time are faded.", 200, a -> {
            TimeField t = new TimeField(8, 0, 140, 1, "", "");
            t.insert('2');
            TimeKeypad k = new TimeKeypad(0, 0, 240, 200);
            k.setTarget(t);
            k.setVisible(true);
            a.add(k);
        }));
        p.add(new Page("Keyboard", "Text", "The on-screen keyboard: letters, digits and symbols (?123 and #+=).", 128, a -> {
            Keyboard k = new Keyboard(0, 4, 240, 120);
            k.setVisible(true);
            a.add(k);
        }));
        // ---- progress and data
        p.add(new Page("LinearProgressIndicator", "Progress", "Progress as a bar.", 36,
            a -> a.add(new LinearProgressIndicator(16, 16, 208, 0.6f))));
        p.add(new Page("CircularProgressIndicator", "Progress", "Progress as a ring.", 64,
            a -> a.add(new CircularProgressIndicator(96, 8, 48, 0.7f))));
        p.add(new Page("StatTile", "Progress", "One value with a caption and a unit, for dashboards.", 76, a -> {
            StatTile t = new StatTile(8, 6, 72, 64, "TEMP", "deg C");
            t.setValue("21.5");
            a.add(t);
            StatTile r = new StatTile(86, 6, 72, 64, "RATE", "s/day");
            r.setValue("+4.2");
            r.setAccent(0x10B981);
            a.add(r);
            StatTile u = new StatTile(164, 6, 68, 64, "UP", "");
            u.setValue("12 d");
            u.setTonal(true);
            a.add(u);
        }));
        p.add(new Page("LineChart", "Progress", "Values over time, one line per series.", 132, a -> {
            LineChart c = new LineChart(8, 6, 224, 120, "Temperature");
            int s = c.addSeries(Colors.PRIMARY);
            float[] v = {18, 19, 21, 20, 23, 24, 22, 25, 26, 24};
            for (float f : v) c.addValue(s, f);
            a.add(c);
        }));
        // ---- containment
        p.add(new Page("Card", "Containment", "A rounded surface with a title and a text.", 84,
            a -> a.add(new Card(8, 6, 224, 72, "Card", "A surface for related content."))));
        p.add(new Page("MediaCard", "Containment", "A card for a picture, with a caption.", 124,
            a -> a.add(new MediaCard(8, 6, 140, 112, "Sunset", 0xF4A261))));
        p.add(new Page("ListItem", "Containment", "A row of a list: a title and a supporting text.", 64, a -> {
            ListItem li = new ListItem(0, 4, 240, 56, "Living room");
            li.setSupportingText("21.5 C, 48 %");
            a.add(li);
        }));
        p.add(new Page("Divider", "Containment", "A thin line between groups.", 24, a -> a.add(new Divider(8, 12, 224))));
        p.add(new Page("Badge", "Containment", "A small count or dot, e.g. on an icon.", 44, a -> {
            a.add(new IconButton(20, 4, 36, Icons.BELL, IconButton.STANDARD));
            a.add(new Badge(46, 2, "3"));
        }));
        p.add(new Page("Banner", "Containment", "A message across the top of a screen, with actions.", 96, a -> {
            Banner b = new Banner(0, 0, 240, 92, "Firmware 1.2 is available.");
            b.add(new Button("Later", 96, 52, 64, 30));
            b.add(new Button("Update", 166, 52, 66, 30));
            a.add(b);
        }));
        p.add(new Page("Carousel", "Containment", "A row of items that scrolls by a drag.", 96, a -> {
            Carousel c = new Carousel(0, 4, 240, 88, 100, 8);
            c.add(new MediaCard(0, 0, 100, 88, "One", 0x8ECAE6));
            c.add(new MediaCard(0, 0, 100, 88, "Two", 0xFFB703));
            c.add(new MediaCard(0, 0, 100, 88, "Three", 0x90BE6D));
            a.add(c);
        }));
        p.add(new Page("ScrollContainer", "Containment", "Content taller than its area: it scrolls by a drag, with a scroll bar.", 120, a -> {
            ScrollContainer s = new ScrollContainer(0, 0, 240, 120);
            for (int i = 0; i < 8; i++) s.add(new ListItem(0, i * 44, 240, 44, "Item " + (i + 1)));
            a.add(s);
        }));
        // ---- overlays
        p.add(new Page("Dialog", "Overlays", "A modal dialog with a title, a message and buttons.", 180, a -> {
            Dialog d = new Dialog(20, 20, 200, 140, "Delete file?", "This cannot be undone.");
            d.add(new Button("Delete", 112, 90, 76, 32));
            d.show();
            a.add(d);
        }));
        p.add(new Page("Menu", "Overlays", "A pop-up list of items; an item can have an icon.", 140, a -> {
            Menu m = new Menu(40, 8, 160);
            m.addItem("Copy", () -> { });
            m.addItem("Paste", () -> { });
            m.addItem("Settings", () -> { });
            m.show();
            a.add(m);
        }));
        p.add(new Page("Snackbar", "Overlays", "A short message at the bottom, with an optional action.", 60, a -> {
            Snackbar s = new Snackbar(8, 8, 224, 44);
            s.show("Message sent", "Undo");
            a.add(s);
        }));
        p.add(new Page("Tooltip", "Overlays", "A short text next to an element for a moment.", 84, a -> {
            a.add(new IconButton(102, 44, 36, Icons.LOCK, IconButton.STANDARD));
            Tooltip t = new Tooltip();
            t.showFor(102, 44, 36, 36, "Locked", 60000);
            a.add(t);
        }));
        p.add(new Page("BottomSheet", "Overlays", "A panel that slides up from the bottom, with items.", 220, a -> {
            BottomSheet b = new BottomSheet(0, 80, 240, 140, "Share");
            b.add(new ListItem(0, 40, 240, 44, "Copy link"));
            b.add(new ListItem(0, 84, 240, 44, "Send by mail"));
            b.show();
            a.add(b);
        }));
        p.add(new Page("Drawer", "Overlays", "A panel from the left edge, e.g. for navigation.", 220, a -> {
            Drawer d = new Drawer(0, 0, 180, 220);
            d.add(new ListItem(0, 16, 180, 44, "Home"));
            d.add(new ListItem(0, 60, 180, 44, "Settings"));
            d.add(new ListItem(0, 104, 180, 44, "About"));
            d.show();
            a.add(d);
        }));
        // ---- navigation
        p.add(new Page("AppBar", "Navigation", "The bar at the top of a screen, with its title.", 44,
            a -> a.add(new AppBar(0, 4, 240, 36, "Settings"))));
        p.add(new Page("StatusBar", "Navigation", "The system bar: the time, Bluetooth, WiFi and the battery.", 32, a -> {
            StatusBar s = new StatusBar(0, 4, 240);
            s.clock().setFixedTime(1764583200000L);  // 10:00 UTC, for the picture
            s.wifi().setConnected(true);
            s.wifi().setStrength(3);
            s.bluetooth().setConnected(true);
            s.battery().setLevel(72);
            s.battery().setShowPercent(true);
            s.addRight(new StatusIconItem(Icons.BELL, null));
            a.add(s);
        }));
        p.add(new Page("TabBar", "Navigation", "Tabs across the top; one is selected.", 52, a -> {
            TabBar t = new TabBar(0, 4, 240, 44);
            t.addTab("Lists");
            t.addTab("Controls");
            t.addTab("About");
            a.add(t);
        }));
        p.add(new Page("NavigationBar", "Navigation", "The bottom navigation: icons with labels, the selected one in a pill.", 64, a -> {
            NavigationBar n = new NavigationBar(0, 4, 240, 56);
            n.addDestination(Icons.MENU, "Home");
            n.addDestination(Icons.SEARCH, "Search");
            n.addDestination(Icons.BELL, "Alerts");
            a.add(n);
        }));
        p.add(new Page("NavigationRail", "Navigation", "Navigation down the side, for wide screens.", 200, a -> {
            NavigationRail r = new NavigationRail(0, 0, 72, 200);
            r.addDestination(Icons.MENU, "Home");
            r.addDestination(Icons.SEARCH, "Search");
            r.addDestination(Icons.BELL, "Alerts");
            r.setSelected(1);
            a.add(r);
        }));
        // ---- pages and input
        p.add(new Page("WifiLoginPage", "Pages", "WiFi selection and login: the networks, the password, Connect.", 240,
            a -> {
                WifiLoginPage w = new WifiLoginPage(0, 0, 240, 240, new SimulatedWifi(), null);
                a.add(w);
            }));
        p.add(new Page("FileDialog", "Pages", "Choosing a file: folders first, sizes, Up, Cancel and Open.", 280, a -> {
            FileDialog f = new FileDialog(0, 0, 240, 280, "Choose a file");
            // the card on the device; on the desktop "files" in the working directory when there is one
            String dir = new java.io.File("/sd").isDirectory() ? "/sd"
                    : new java.io.File("files").isDirectory() ? "files" : System.getProperty("user.dir");
            f.open(dir);
            a.add(f);
        }));
        p.add(new Page("GestureArea", "Pages", "An invisible area that reports taps, long presses and swipes (left: next, right: previous).", 72, a -> {
            a.add(new Box(new Bounds(8, 6, 224, 60), "swipe or tap here", C));
            a.add(new GestureArea(8, 6, 224, 60));
        }));
        // ---- icons and layouts
        p.add(new Page("Icons", "Icons", "The icons of Icons.draw(), and the signal, WiFi and battery indicators.", 280,
            a -> a.add(new IconSheet(4, 4, 232, 276))));
        p.add(new Page("LinearLayout", "Layouts", "Items side by side or one above the other, equal or weighted.", 64, a -> {
            LinearLayout row = new LinearLayout(new Bounds(8, 6, 224, 24), LinearLayout.HORIZONTAL, 6);
            for (int i = 0; i < 3; i++) a.add(new Box(row.itemRect(i, 3), "" + (i + 1), A));
            LinearLayout weighted = new LinearLayout(new Bounds(8, 34, 224, 24), LinearLayout.HORIZONTAL, 6);
            float[] w = {1, 2, 1};
            for (int i = 0; i < 3; i++) a.add(new Box(weighted.itemRect(i, w), "w" + (int) w[i], B));
        }));
        p.add(new Page("GridLayout", "Layouts", "Cells of the same size, as many columns as fit.", 112, a -> {
            GridLayout g = new GridLayout(new Bounds(8, 6, 224, 100), 66, 30, 6);
            for (int i = 0; i < 8; i++) a.add(new Box(g.cellRect(i), "" + (i + 1), A));
        }));
        p.add(new Page("FlowLayout", "Layouts", "Items of different widths, wrapping to the next row.", 84, a -> {
            FlowLayout f = new FlowLayout(new Bounds(8, 6, 224, 80), 6);
            String[] tags = {"Kitchen", "Living room", "Bath", "Garden", "Garage", "Office"};
            for (String t : tags) a.add(new Box(f.next(Canvas.textWidth(Canvas.BODY, t) + 20, 28), t, B));
        }));
        p.add(new Page("SplitLayout", "Layouts", "Two panes: a fixed size or a share for the first, the rest for the second.", 84, a -> {
            SplitLayout s = SplitLayout.ratio(new Bounds(8, 6, 224, 72), LinearLayout.HORIZONTAL, 0.35f, 6);
            a.add(new Box(s.firstRect(), "nav", A));
            a.add(new Box(s.secondRect(), "content", B));
        }));
        p.add(new Page("TableLayout", "Layouts", "Columns and rows of their own sizes.", 104, a -> {
            TableLayout t = new TableLayout(new Bounds(8, 6, 224, 92), new int[] {120, 98}, new int[] {30, 56}, 6);
            for (int r = 0; r < 2; r++) {
                for (int c = 0; c < 2; c++) a.add(new Box(t.cellRect(r, c), r + "," + c, r == 0 ? A : C));
            }
        }));
        p.add(new Page("AnchorLayout", "Layouts", "A rectangle at a corner, an edge or the center.", 104, a -> {
            Bounds area = new Bounds(8, 6, 224, 92);
            a.add(new Box(area, "", C));
            AnchorLayout l = new AnchorLayout(area, 6);
            a.add(new Box(l.rect(AnchorLayout.TOP_LEFT, 40, 22), "TL", A));
            a.add(new Box(l.rect(AnchorLayout.CENTER, 40, 22), "C", A));
            a.add(new Box(l.rect(AnchorLayout.BOTTOM_RIGHT, 40, 22), "BR", A));
        }));
        p.add(new Page("StackLayout", "Layouts", "A rectangle centered on another, or a row of overlapping ones.", 64, a -> {
            Bounds button = new Bounds(8, 8, 100, 48);
            a.add(new Box(button, "", B));
            a.add(new Box(new StackLayout(button).centered(28, 28), "+", A));
            StackLayout avatars = new StackLayout(new Bounds(130, 14, 0, 0), 22);
            for (int i = 0; i < 4; i++) a.add(new Box(avatars.offset(i, 36, 36), "" + (char) ('A' + i), i % 2 == 0 ? A : C));
        }));
        p.add(new Page("RadialLayout", "Layouts", "Items evenly spaced on a circle (a dial).", 150, a -> {
            RadialLayout r = new RadialLayout(new Bounds(0, 0, 240, 150), 56);
            for (int i = 0; i < 8; i++) a.add(new Box(r.itemRect(i, 8, 30, 24), "" + (i + 1), i % 2 == 0 ? A : B));
        }));
        return p;
    }

    private static int index;

    public static void main(String[] args) throws InterruptedException {
        ArrayList<Page> pages = pages();
        show(pages);
    }

    // The page `index` with its title, its area, its text and the < and > buttons.
    private static void show(final ArrayList<Page> pages) throws InterruptedException {
        final Page page = pages.get(index);
        Container root = new Container(0, 0, 240, 320);
        root.add(new AppBar(0, 0, 240, 36, page.name));
        Container area = new Container(0, 40, 240, page.height);
        page.builder.build(area);
        int below = 40 + page.height + 4;
        TextBlock about = new TextBlock(8, below, 224, 0, page.group + ": " + page.about);
        if (below < 270) {
            about.setBounds(8, below, 224, about.heightFor(224));
            root.add(about);
        }
        GestureArea swipe = new GestureArea(0, Math.min(below, 270), 240, 276 - Math.min(below, 270));
        swipe.setListener(new GestureArea.Listener() {
            public void tapped(int x, int y) {
            }

            public void swiped(boolean toNext) {
                go(pages, toNext ? 1 : -1);
            }

            public void longPressed(int x, int y) {
            }
        });
        root.add(swipe);
        root.add(area);
        Button prev = new Button("<", 8, 280, 56, 32);
        prev.setOnClick(() -> go(pages, -1));
        Button next = new Button(">", 176, 280, 56, 32);
        next.setOnClick(() -> go(pages, 1));
        root.add(prev);
        root.add(next);
        root.add(new Label((index + 1) + " / " + pages.size(), Canvas.BODY, 96, 288, 48, 20));
        Gui.run(root);
    }

    private static void go(ArrayList<Page> pages, int step) {
        index = (index + step + pages.size()) % pages.size();
        try {
            show(pages);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
