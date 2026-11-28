package java.util;

// Time zones as fixed offsets from UTC, without java.time: "UTC", "GMT", and "GMT+hh:mm" / "GMT-hh:mm" (or hhmm, h).
// Named zones (such as "Europe/Berlin") have no rules here: they, and the IDs not known, are GMT, as the JDK maps
// unknown IDs. Daylight saving time is not used. The default zone is UTC.
/**
 * A time zone with a fixed offset from UTC. Named zones are mapped to GMT.
 */
public class TimeZone {
    public static final int SHORT = 0;
    public static final int LONG = 1;

    private final String id;
    private final int offset;  // milliseconds from UTC

    private TimeZone(String id, int offset) {
        this.id = id;
        this.offset = offset;
    }

    public static TimeZone getTimeZone(String id) {
        if (id.equals("GMT") || id.equals("UTC")) return new TimeZone(id, 0);
        if (id.startsWith("GMT") && id.length() > 4 && (id.charAt(3) == '+' || id.charAt(3) == '-')) {
            try {
                int sign = id.charAt(3) == '-' ? -1 : 1;
                String digits = id.substring(4);
                int hours, minutes = 0;
                int colon = digits.indexOf(':');
                if (colon >= 0) {
                    hours = Integer.parseInt(digits.substring(0, colon));
                    minutes = Integer.parseInt(digits.substring(colon + 1));
                } else if (digits.length() <= 2) {
                    hours = Integer.parseInt(digits);
                } else if (digits.length() == 4) {
                    hours = Integer.parseInt(digits.substring(0, 2));
                    minutes = Integer.parseInt(digits.substring(2));
                } else {
                    return new TimeZone("GMT", 0);
                }
                if (hours > 23 || minutes > 59) return new TimeZone("GMT", 0);
                String normalized = "GMT" + (sign < 0 ? "-" : "+") + pad2(hours) + ":" + pad2(minutes);
                return new TimeZone(normalized, sign * (hours * 3600000 + minutes * 60000));
            } catch (NumberFormatException e) {
                return new TimeZone("GMT", 0);
            }
        }
        return new TimeZone("GMT", 0);
    }

    private static String pad2(int v) {
        return v < 10 ? "0" + v : Integer.toString(v);
    }

    public static TimeZone getDefault() {
        return new TimeZone("UTC", 0);
    }

    public String getID() {
        return id;
    }

    public String getDisplayName(boolean daylight, int style, Locale locale) {
        return id;
    }

    public int getRawOffset() {
        return offset;
    }

    // The offset from UTC, in milliseconds (the same at every instant: no daylight saving time).
    public int getOffset(long date) {
        return offset;
    }

    public boolean useDaylightTime() {
        return false;
    }

    public boolean inDaylightTime(Date date) {
        return false;
    }

    public int getDSTSavings() {
        return 0;
    }

    public static String[] getAvailableIDs() {
        return new String[] { "UTC", "GMT" };
    }
}
