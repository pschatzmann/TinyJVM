package tinyjvm.gui;

// An entry field for a time of day (24 hours), typed with a TimeKeypad. It takes digits and a colon: "7:30",
// "07:30", "7" (7:00). The colon may be left out: a digit that cannot continue the hours starts the minutes
// ("730" gives "7:30"). Only characters that can still give a valid time are accepted (accepts()), so the keypad
// disables the others.
//
//   TimeField time = new TimeField(12, 50, 140, 56, "Alarm", "e.g. 7:30");
//   TimeKeypad keypad = new TimeKeypad(0, 150, 240, 170);
//   keypad.setTarget(time);
//   time.setOnFocus(new Runnable() { public void run() { keypad.setVisible(true); } });
public class TimeField extends Widget {
    private final String label;
    private final String placeholder;
    private String digits = "";
    private boolean focused;
    private Runnable onFocus;
    private Runnable onSubmit;
    private boolean down;

    public TimeField(int x, int y, int width, int height, String label, String placeholder) {
        super(x, y, width, height);
        this.label = label == null ? "" : label;
        this.placeholder = placeholder == null ? "" : placeholder;
    }

    // Called when the field is tapped (e.g. to show the keypad).
    public void setOnFocus(Runnable handler) {
        onFocus = handler;
    }

    // Called by the Done key of the keypad.
    public void setOnSubmit(Runnable handler) {
        onSubmit = handler;
    }

    void submit() {
        if (onSubmit != null) onSubmit.run();
    }

    // Whether the character (a digit or ':') can follow the entry.
    public boolean accepts(char c) {
        return next(c) != null;
    }

    // Adds a digit or ':' (ignored when it cannot give a valid time).
    public void insert(char c) {
        String n = next(c);
        if (n != null) digits = n;
    }

    public void backspace() {
        if (!digits.isEmpty()) digits = digits.substring(0, digits.length() - 1);
    }

    public void clear() {
        digits = "";
    }

    public boolean isEmpty() {
        return digits.isEmpty();
    }

    // Whether the entry is a time ("7", "07:30"), not empty or incomplete ("7:", "7:3").
    public boolean isComplete() {
        return minutesOfDay() >= 0;
    }

    public void setTime(int hour, int minute) {
        hour = ((hour % 24) + 24) % 24;
        minute = ((minute % 60) + 60) % 60;
        digits = (hour < 10 ? "0" : "") + hour + ":" + (minute < 10 ? "0" : "") + minute;
    }

    // The time as minutes after midnight, or -1 when the entry is not a time.
    public int minutesOfDay() {
        int colon = digits.indexOf(':');
        String hours = colon < 0 ? digits : digits.substring(0, colon);
        String minutes = colon < 0 ? "" : digits.substring(colon + 1);
        if (hours.isEmpty() || (colon >= 0 && minutes.length() != 2)) return -1;
        int h = Integer.parseInt(hours);
        int m = minutes.isEmpty() ? 0 : Integer.parseInt(minutes);
        return h > 23 || m > 59 ? -1 : h * 60 + m;
    }

    // The entry as typed ("7:30"), "" when empty.
    public String text() {
        return digits;
    }

    public boolean isFocused() {
        return focused;
    }

    public void blur() {
        focused = false;
    }

    @Override
    protected void paint(int ox, int oy) {
        absX = ox + x;
        absY = oy + y;
        int labelH = label.isEmpty() ? 0 : 16;
        int accent = focused ? Colors.PRIMARY : Colors.ON_SURFACE_VARIANT;
        if (labelH > 0) Canvas.text(Canvas.BODY, label, absX, absY, accent);
        int by = absY + labelH, bh = height - labelH;
        Canvas.fillRoundRect(absX, by, width, bh, 8, focused ? Colors.PRIMARY : Colors.OUTLINE);
        Canvas.fillRoundRect(absX + 1, by + 1, width - 2, bh - 2, 7, Colors.SURFACE);
        boolean hint = digits.isEmpty();
        String shown = hint ? placeholder : digits;
        int font = hint ? Canvas.BODY : Canvas.TITLE;
        int lh = Canvas.textHeight(font);
        int ty = by + (bh - lh) / 2;
        Canvas.text(font, shown, absX + 10, ty, hint ? Colors.ON_SURFACE_VARIANT : Colors.ON_SURFACE);
        if (focused) {
            int cx = absX + 11 + (hint ? 0 : Canvas.textWidth(font, shown));
            Canvas.fillRect(cx, ty, 2, lh, Colors.PRIMARY);
        }
    }

    @Override
    protected void press(int px, int py) {
        down = true;
    }

    @Override
    protected void release(int px, int py) {
        if (down && containsLastPaint(px, py)) {
            focused = true;
            if (onFocus != null) onFocus.run();
        }
        down = false;
    }

    // The entry after adding c, or null when c does not fit: hours (1-2 digits, at most 23), an optional ':'
    // and minutes (2 digits, at most 59). A digit that cannot continue the hours starts the minutes.
    private String next(char c) {
        int colon = digits.indexOf(':');
        String hours = colon < 0 ? digits : digits.substring(0, colon);
        if (c == ':') return colon < 0 && !hours.isEmpty() ? digits + ":" : null;
        if (c < '0' || c > '9') return null;
        if (colon >= 0) {
            String minutes = digits.substring(colon + 1);
            if (minutes.length() >= 2 || (minutes.isEmpty() && c > '5')) return null;
            return digits + c;
        }
        if (hours.length() < 2 && Integer.parseInt(hours + c) <= 23) return digits + c;
        if (!hours.isEmpty() && c <= '5') return digits + ":" + c;
        return null;
    }
}
