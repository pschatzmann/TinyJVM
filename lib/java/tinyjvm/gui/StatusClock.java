package tinyjvm.gui;

import java.text.SimpleDateFormat;
import java.util.Date;

// The time (and date) in a status bar, formatted with SimpleDateFormat (default "HH:mm"). It reads the clock
// about once a second. Until the device has a valid time (after 2001, e.g. once SNTP has set it) it shows the
// placeholder, which is empty by default: then the clock takes no room in the bar.
public class StatusClock extends StatusIconItem {
    private static final long MIN_VALID_MILLIS = 978307200000L;  // 2001-01-01

    private SimpleDateFormat format = new SimpleDateFormat("HH:mm");
    private String placeholder = "";
    private long lastPoll = -1;
    private long fixedTime;

    public StatusClock() {
        super(null, "");
    }

    // A SimpleDateFormat pattern, e.g. "HH:mm" or "HH:mm EEE d MMM".
    public void setFormat(String pattern) {
        format = new SimpleDateFormat(pattern);
        refresh();
    }

    // Shown while the time is not valid.
    public void setPlaceholder(String text) {
        placeholder = text == null ? "" : text;
        refresh();
    }

    // Shows this time (milliseconds since 1970) instead of the clock's, e.g. for a picture; 0 goes back to the clock.
    public void setFixedTime(long millis) {
        fixedTime = millis;
        refresh();
    }

    // Reads the time now instead of at the next poll.
    public void refresh() {
        long now = fixedTime != 0 ? fixedTime : System.currentTimeMillis();
        setText(now < MIN_VALID_MILLIS ? placeholder : format.format(new Date(now)));
    }

    @Override
    protected int measureWidth(int height) {
        long now = System.currentTimeMillis();
        if (lastPoll < 0 || now - lastPoll >= 1000) {
            lastPoll = now;
            refresh();
        }
        return super.measureWidth(height);
    }
}
