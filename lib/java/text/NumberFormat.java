package java.text;

import java.math.BigDecimal;
import java.math.RoundingMode;

// Formats and parses numbers (java.text.NumberFormat, the US English defaults).
/**
 * Base class for formatting and parsing numbers in a locale.
 */
public abstract class NumberFormat extends Format {
    public static final int INTEGER_FIELD = 0;
    public static final int FRACTION_FIELD = 1;

    protected int maximumFractionDigits = 3;
    protected int minimumFractionDigits = 0;
    protected int maximumIntegerDigits = 40;
    protected int minimumIntegerDigits = 1;
    protected boolean groupingUsed = true;
    protected boolean parseIntegerOnly = false;
    protected RoundingMode roundingMode = RoundingMode.HALF_EVEN;

    protected NumberFormat() {}

    public static NumberFormat getInstance() {
        return new DecimalFormat("#,##0.###");
    }

    public static NumberFormat getNumberInstance() {
        return getInstance();
    }

    public static NumberFormat getIntegerInstance() {
        DecimalFormat f = new DecimalFormat("#,##0");
        f.setParseIntegerOnly(true);
        return f;
    }

    public static NumberFormat getPercentInstance() {
        return new DecimalFormat("#,##0%");
    }

    public static NumberFormat getCurrencyInstance() {
        return new DecimalFormat("$#,##0.00");
    }

    public static NumberFormat getInstance(java.util.Locale locale) {
        return getInstance();
    }

    public final String format(double number) {
        return format(number, new StringBuffer(), new FieldPosition(0)).toString();
    }

    public final String format(long number) {
        return format(number, new StringBuffer(), new FieldPosition(0)).toString();
    }

    public abstract StringBuffer format(double number, StringBuffer toAppendTo, FieldPosition pos);

    public abstract StringBuffer format(long number, StringBuffer toAppendTo, FieldPosition pos);

    public StringBuffer format(Object number, StringBuffer toAppendTo, FieldPosition pos) {
        if (number instanceof Long || number instanceof Integer || number instanceof Short || number instanceof Byte) {
            return format(((Number) number).longValue(), toAppendTo, pos);
        }
        if (number instanceof Number) {
            return format(((Number) number).doubleValue(), toAppendTo, pos);
        }
        throw new IllegalArgumentException("Cannot format given Object as a Number");
    }

    public Object parseObject(String source, ParsePosition pos) {
        return parse(source, pos);
    }

    public Number parse(String source) throws ParseException {
        ParsePosition pos = new ParsePosition(0);
        Number n = parse(source, pos);
        if (pos.getIndex() == 0) throw new ParseException("Unparseable number: \"" + source + "\"", pos.getErrorIndex());
        return n;
    }

    // Parses the number at the position: a Long when it is integral, else a Double.
    public abstract Number parse(String source, ParsePosition pos);

    public boolean isParseIntegerOnly() {
        return parseIntegerOnly;
    }

    public void setParseIntegerOnly(boolean value) {
        parseIntegerOnly = value;
    }

    public boolean isGroupingUsed() {
        return groupingUsed;
    }

    public void setGroupingUsed(boolean newValue) {
        groupingUsed = newValue;
    }

    public int getMaximumIntegerDigits() {
        return maximumIntegerDigits;
    }

    public void setMaximumIntegerDigits(int newValue) {
        maximumIntegerDigits = Math.max(0, newValue);
        if (minimumIntegerDigits > maximumIntegerDigits) minimumIntegerDigits = maximumIntegerDigits;
    }

    public int getMinimumIntegerDigits() {
        return minimumIntegerDigits;
    }

    public void setMinimumIntegerDigits(int newValue) {
        minimumIntegerDigits = Math.max(0, newValue);
        if (minimumIntegerDigits > maximumIntegerDigits) maximumIntegerDigits = minimumIntegerDigits;
    }

    public int getMaximumFractionDigits() {
        return maximumFractionDigits;
    }

    public void setMaximumFractionDigits(int newValue) {
        maximumFractionDigits = Math.max(0, newValue);
        if (maximumFractionDigits < minimumFractionDigits) minimumFractionDigits = maximumFractionDigits;
    }

    public int getMinimumFractionDigits() {
        return minimumFractionDigits;
    }

    public void setMinimumFractionDigits(int newValue) {
        minimumFractionDigits = Math.max(0, newValue);
        if (maximumFractionDigits < minimumFractionDigits) maximumFractionDigits = minimumFractionDigits;
    }

    public RoundingMode getRoundingMode() {
        return roundingMode;
    }

    public void setRoundingMode(RoundingMode roundingMode) {
        this.roundingMode = roundingMode;
    }

    // The exact decimal value of a double, which is what the rounding works on (as in the JDK:
    // 0.35 is 0.34999..., so it rounds down).
    static BigDecimal toDecimal(double value) {
        return new BigDecimal(value);
    }
}
