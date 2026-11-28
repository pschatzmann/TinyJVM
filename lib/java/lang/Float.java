package java.lang;

/**
 * Wrapper for a float value, with conversions to and from its bit representation.
 */
public final class Float extends Number implements Comparable<Float> {
    public static final float MIN_VALUE = 1.4e-45f;
    public static final float MAX_VALUE = 3.4028235e+38f;
    public static final float POSITIVE_INFINITY = 1.0f / 0.0f;
    public static final float NEGATIVE_INFINITY = -1.0f / 0.0f;
    public static final float NaN = 0.0f / 0.0f;
    public static final Class<Float> TYPE = (Class<Float>) Primitives.of("float");

    private final float value;

    public Float(float value) { this.value = value; }

    public Float(double value) { this.value = (float) value; }

    public static Float valueOf(float f) { return new Float(f); }

    public static Float valueOf(String s) { return new Float(parseFloat(s)); }

    public static float parseFloat(String s) { return (float) Double.parseDouble(s); }

    public static String toString(float f) { return String.valueOf(f); }

    public static boolean isNaN(float v) { return v != v; }

    public static boolean isInfinite(float v) { return v == POSITIVE_INFINITY || v == NEGATIVE_INFINITY; }

    public static boolean isFinite(float f) { return !isNaN(f) && !isInfinite(f); }

    public static int compare(float a, float b) {
        if (a < b) return -1;
        if (a > b) return 1;
        return floatToIntBits(a) == floatToIntBits(b) ? 0 : (isNaN(a) ? (isNaN(b) ? 0 : 1) : -1);
    }

    public static native int floatToIntBits(float value);

    public static native int floatToRawIntBits(float value);

    public static native float intBitsToFloat(int bits);

    public boolean isNaN() { return isNaN(value); }

    public boolean isInfinite() { return isInfinite(value); }

    public float floatValue() { return value; }

    public double doubleValue() { return value; }

    public int intValue() { return (int) value; }

    public long longValue() { return (long) value; }

    public String toString() { return String.valueOf(value); }

    public int hashCode() { return floatToIntBits(value); }

    public boolean equals(Object o) {
        return o instanceof Float && floatToIntBits(((Float) o).value) == floatToIntBits(value);
    }

    public int compareTo(Float other) { return compare(value, other.value); }
}
