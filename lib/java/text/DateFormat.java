package java.text;

import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

// Formats and parses dates (java.text.DateFormat, the US English styles).
/**
 * Base class for formatting and parsing dates and times.
 */
public abstract class DateFormat extends Format {
    // Style constants, as in the JDK (FULL, LONG, MEDIUM, SHORT, DEFAULT).
    public static final int FULL = 0;
    public static final int LONG = 1;
    public static final int MEDIUM = 2;
    public static final int SHORT = 3;
    public static final int DEFAULT = MEDIUM;

    // US English patterns for each style.
    private static final String[] DATE_PATTERNS = {"EEEE, MMMM d, yyyy", "MMMM d, yyyy", "MMM d, yyyy", "M/d/yy"};
    private static final String[] TIME_PATTERNS = {"h:mm:ss a z", "h:mm:ss a z", "h:mm:ss a", "h:mm a"};

    protected TimeZone zone = TimeZone.getTimeZone("UTC");
    protected boolean lenient = true;

    protected DateFormat() {}

    public static Locale[] getAvailableLocales() {
        return Locale.getAvailableLocales();
    }

    public static DateFormat getDateInstance(int style, Locale locale) {
        return new SimpleDateFormat(DATE_PATTERNS[style]);
    }

    public static DateFormat getTimeInstance(int style, Locale locale) {
        return new SimpleDateFormat(TIME_PATTERNS[style]);
    }

    public static DateFormat getDateTimeInstance(int dateStyle, int timeStyle, Locale locale) {
        return new SimpleDateFormat(DATE_PATTERNS[dateStyle] + ", " + TIME_PATTERNS[timeStyle]);
    }

    public static DateFormat getInstance() {
        return getDateTimeInstance(SHORT, SHORT, null);
    }

    public static DateFormat getDateInstance() {
        return getDateInstance(DEFAULT, null);
    }

    public static DateFormat getTimeInstance() {
        return getTimeInstance(DEFAULT, null);
    }

    public static DateFormat getDateTimeInstance() {
        return getDateTimeInstance(DEFAULT, DEFAULT, null);
    }

    public void setTimeZone(TimeZone zone) {
        this.zone = zone;
    }

    public TimeZone getTimeZone() {
        return zone;
    }

    public void setLenient(boolean lenient) {
        this.lenient = lenient;
    }

    public boolean isLenient() {
        return lenient;
    }

    public final String format(Date date) {
        return format(date, new StringBuffer(), new FieldPosition(0)).toString();
    }

    public StringBuffer format(Object obj, StringBuffer toAppendTo, FieldPosition fieldPosition) {
        if (obj instanceof Date) return format((Date) obj, toAppendTo, fieldPosition);
        if (obj instanceof Number) return format(new Date(((Number) obj).longValue()), toAppendTo, fieldPosition);
        throw new IllegalArgumentException("Cannot format given Object as a Date");
    }

    public abstract StringBuffer format(Date date, StringBuffer toAppendTo, FieldPosition fieldPosition);

    public Date parse(String source) throws ParseException {
        ParsePosition pos = new ParsePosition(0);
        Date result = parse(source, pos);
        if (pos.getIndex() == 0) throw new ParseException("Unparseable date: \"" + source + "\"", pos.getErrorIndex());
        return result;
    }

    public abstract Date parse(String source, ParsePosition pos);

    public Object parseObject(String source, ParsePosition pos) {
        return parse(source, pos);
    }
}
