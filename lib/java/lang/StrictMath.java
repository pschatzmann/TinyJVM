package java.lang;

// Strict math functions (java.lang.StrictMath). The VM computes every function with the same
// results on all hosts, so StrictMath has the behaviour of Math for the functions it has here.
/**
 * Math functions that give the same results on every platform. Here they delegate to Math.
 */
public final class StrictMath {
    private StrictMath() {
    }

    public static double nextUp(double d) {
        if (Double.isNaN(d) || d == Double.POSITIVE_INFINITY) return d;
        d += 0.0d;
        return Double.longBitsToDouble(Double.doubleToRawLongBits(d) + ((d >= 0.0d) ? 1L : -1L));
    }

    public static double nextDown(double d) {
        if (Double.isNaN(d) || d == Double.NEGATIVE_INFINITY) return d;
        if (d == 0.0d) return -Double.MIN_VALUE;
        return Double.longBitsToDouble(Double.doubleToRawLongBits(d) + ((d > 0.0d) ? -1L : 1L));
    }

    public static float nextUp(float f) {
        if (Float.isNaN(f) || f == Float.POSITIVE_INFINITY) return f;
        f += 0.0f;
        return Float.intBitsToFloat(Float.floatToRawIntBits(f) + ((f >= 0.0f) ? 1 : -1));
    }

    public static float nextDown(float f) {
        if (Float.isNaN(f) || f == Float.NEGATIVE_INFINITY) return f;
        if (f == 0.0f) return -Float.MIN_VALUE;
        return Float.intBitsToFloat(Float.floatToRawIntBits(f) + ((f > 0.0f) ? -1 : 1));
    }

    public static double abs(double a) { return Math.abs(a); }

    public static int abs(int a) { return Math.abs(a); }

    public static long abs(long a) { return Math.abs(a); }

    public static double sqrt(double a) { return Math.sqrt(a); }

    public static double pow(double a, double b) { return Math.pow(a, b); }

    public static double floor(double a) { return Math.floor(a); }

    public static double ceil(double a) { return Math.ceil(a); }

    public static int max(int a, int b) { return Math.max(a, b); }

    public static int min(int a, int b) { return Math.min(a, b); }

    public static double max(double a, double b) { return Math.max(a, b); }

    public static double min(double a, double b) { return Math.min(a, b); }
}
