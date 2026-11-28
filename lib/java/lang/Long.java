package java.lang;

/**
 * Wrapper for a long value, with parsing, formatting and bit operations.
 */
public final class Long extends Number implements Comparable<Long> {
    public static int compareUnsigned(long x, long y) {
        return compare(x + Long.MIN_VALUE, y + Long.MIN_VALUE);
    }

    public static final Class<Long> TYPE = (Class<Long>) Primitives.of("long");

    public static final long MIN_VALUE = 0x8000000000000000L;
    public static final long MAX_VALUE = 0x7fffffffffffffffL;

    private final long value;

    public Long(long value) { this.value = value; }

    public static Long valueOf(long l) { return new Long(l); }
    public static Long valueOf(String s) { return new Long(parseLong(s)); }

    public static String toString(long l) { return String.valueOf(l); }

    private static final char[] UNSIGNED_DIGITS = "0123456789abcdef".toCharArray();

    // The unsigned value of i in a radix that is a power of two (1 << shift).
    private static String toUnsignedString(long i, int shift) {
        char[] buf = new char[64];
        int pos = 64;
        int mask = (1 << shift) - 1;
        do {
            buf[--pos] = UNSIGNED_DIGITS[(int) (i & mask)];
            i >>>= shift;
        } while (i != 0);
        return new String(buf, pos, 64 - pos);
    }

    public static String toHexString(long i) { return toUnsignedString(i, 4); }

    public static String toOctalString(long i) { return toUnsignedString(i, 3); }

    public static String toBinaryString(long i) { return toUnsignedString(i, 1); }

    public static int compare(long x, long y) { return x < y ? -1 : (x == y ? 0 : 1); }

    public long longValue() { return value; }

    public int intValue() { return (int) value; }

    public String toString() { return String.valueOf(value); }

    public int hashCode() { return (int) (value ^ (value >>> 32)); }

    public boolean equals(Object o) {
        return o instanceof Long && ((Long) o).value == value;
    }

    public int compareTo(Long other) { return compare(value, other.value); }

    public static long parseLong(String s, int radix) throws NumberFormatException {
        if (s == null) throw new NumberFormatException("null");
        int len = s.length();
        if (len == 0) throw new NumberFormatException("empty string");
        boolean negative = false;
        int i = 0;
        char first = s.charAt(0);
        if (first == '-' || first == '+') {
            negative = first == '-';
            i = 1;
            if (len == 1) throw new NumberFormatException(s);
        }
        // Accumulate negatively, so that Long.MIN_VALUE is representable.
        long result = 0;
        for (; i < len; i++) {
            int digit = Character.digit(s.charAt(i), radix);
            if (digit < 0) throw new NumberFormatException(s);
            result = result * radix - digit;
        }
        if (!negative) {
            if (result == Long.MIN_VALUE) throw new NumberFormatException(s);
            result = -result;
        }
        return result;
    }

    public static long parseLong(String s) {
        if (s == null) throw new NumberFormatException("null");
        int len = s.length();
        if (len == 0) throw new NumberFormatException("empty string");
        int i = 0;
        boolean negative = false;
        char first = s.charAt(0);
        if (first == '-' || first == '+') {
            negative = first == '-';
            i = 1;
            if (len == 1) throw new NumberFormatException(s);
        }
        long limit = negative ? MIN_VALUE : -MAX_VALUE;
        long multmin = limit / 10;
        long result = 0;
        for (; i < len; i++) {
            char c = s.charAt(i);
            if (c < '0' || c > '9') throw new NumberFormatException(s);
            int digit = c - '0';
            if (result < multmin) throw new NumberFormatException(s);
            result *= 10;
            if (result < limit + digit) throw new NumberFormatException(s);
            result -= digit;
        }
        return negative ? result : -result;
    }

    public static String toString(long i, int radix) {
        if (radix < 2 || radix > 36) radix = 10;
        if (radix == 10) return String.valueOf(i);
        StringBuilder sb = new StringBuilder();
        boolean negative = i < 0;
        // Work with non-positive values so that MIN_VALUE needs no special case.
        long v = negative ? i : -i;
        do {
            int digit = (int) -(v % radix);
            sb.append(Character.forDigit(digit, radix));
            v /= radix;
        } while (v != 0);
        if (negative) sb.append('-');
        return sb.reverse().toString();
    }

    public static int numberOfLeadingZeros(long i) {
        int x = (int) (i >>> 32);
        return x == 0 ? 32 + Integer.numberOfLeadingZeros((int) i) : Integer.numberOfLeadingZeros(x);
    }

    public static int numberOfTrailingZeros(long i) {
        int x = (int) i;
        return x == 0 ? 32 + Integer.numberOfTrailingZeros((int) (i >>> 32)) : Integer.numberOfTrailingZeros(x);
    }

    public static int signum(long i) {
        return (int) ((i >> 63) | (-i >>> 63));
    }

    public static long rotateLeft(long i, int distance) {
        return (i << distance) | (i >>> -distance);
    }

    public static long rotateRight(long i, int distance) {
        return (i >>> distance) | (i << -distance);
    }

    public float floatValue() { return value; }

    public double doubleValue() { return value; }

    // The value of the system property, or the default when it is missing or not a number.
    public static Long getLong(String nm) {
        return getLong(nm, null);
    }

    public static Long getLong(String nm, long val) {
        Long value = getLong(nm, Long.valueOf(val));
        return value;
    }

    public static Long getLong(String nm, Long val) {
        String v = null;
        if (nm != null && !nm.isEmpty()) v = System.getProperty(nm);
        if (v != null) {
            try {
                return Long.valueOf(decode(v));
            } catch (NumberFormatException e) {
                // the default is used
            }
        }
        return val;
    }

    // Decodes a decimal, hexadecimal (0x, 0X, #) or octal (leading 0) number with an optional sign.
    public static Long decode(String nm) throws NumberFormatException {
        if (nm == null) throw new NullPointerException();
        if (nm.length() == 0) throw new NumberFormatException("Zero length string");
        int index = 0;
        boolean negative = false;
        char first = nm.charAt(0);
        if (first == '-' || first == '+') {
            negative = first == '-';
            index++;
        }
        int radix = 10;
        if (nm.startsWith("0x", index) || nm.startsWith("0X", index)) {
            index += 2;
            radix = 16;
        } else if (nm.startsWith("#", index)) {
            index++;
            radix = 16;
        } else if (nm.startsWith("0", index) && nm.length() > index + 1) {
            index++;
            radix = 8;
        }
        if (nm.startsWith("-", index) || nm.startsWith("+", index)) {
            throw new NumberFormatException("Sign character in wrong position");
        }
        String digits = nm.substring(index);
        long magnitude = Long.parseLong(digits, radix);
        return Long.valueOf(negative ? -magnitude : magnitude);
    }
    // Java 8: the binary operators for stream reductions.
    public static long sum(long a, long b) {
        return a + b;
    }

    public static long max(long a, long b) {
        return Math.max(a, b);
    }

    public static long min(long a, long b) {
        return Math.min(a, b);
    }
}
