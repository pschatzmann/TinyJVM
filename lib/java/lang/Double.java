package java.lang;

/**
 * Wrapper for a double value, with conversions to and from its bit representation.
 */
public final class Double extends Number implements Comparable<Double> {
    public static final double MIN_VALUE = 4.9e-324;
    public static final double MAX_VALUE = 1.7976931348623157e+308;
    public static final double POSITIVE_INFINITY = 1.0 / 0.0;
    public static final double NEGATIVE_INFINITY = -1.0 / 0.0;
    public static final double NaN = 0.0 / 0.0;
    public static final Class<Double> TYPE = (Class<Double>) Primitives.of("double");

    private final double value;

    public Double(double value) { this.value = value; }

    public static Double valueOf(double d) { return new Double(d); }

    public static Double valueOf(String s) { return new Double(parseDouble(s)); }

    // Implemented natively (strtod); the VM rejects malformed input with NumberFormatException.
    public static native double parseDouble(String s);

    public static native String toString(double d);

    public static native long doubleToLongBits(double value);

    public static native long doubleToRawLongBits(double value);

    public static native double longBitsToDouble(long bits);

    public static boolean isNaN(double v) { return v != v; }

    public static boolean isInfinite(double v) { return v == POSITIVE_INFINITY || v == NEGATIVE_INFINITY; }

    public static boolean isFinite(double d) { return !isNaN(d) && !isInfinite(d); }

    public static int compare(double a, double b) {
        if (a < b) return -1;
        if (a > b) return 1;
        long x = doubleToLongBits(a), y = doubleToLongBits(b);
        return x == y ? 0 : (x < y ? -1 : 1);
    }

    public boolean isNaN() { return isNaN(value); }

    public boolean isInfinite() { return isInfinite(value); }

    public double doubleValue() { return value; }

    public float floatValue() { return (float) value; }

    public int intValue() { return (int) value; }

    public long longValue() { return (long) value; }

    public String toString() { return toString(value); }

    public int hashCode() {
        long bits = doubleToLongBits(value);
        return (int) (bits ^ (bits >>> 32));
    }

    public boolean equals(Object o) {
        return o instanceof Double && doubleToLongBits(((Double) o).value) == doubleToLongBits(value);
    }

    public int compareTo(Double other) { return compare(value, other.value); }
    // Java 8: the binary operators for stream reductions.
    public static double sum(double a, double b) {
        return a + b;
    }

    public static double max(double a, double b) {
        return Math.max(a, b);
    }

    public static double min(double a, double b) {
        return Math.min(a, b);
    }
}
