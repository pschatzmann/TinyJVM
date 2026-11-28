package java.lang;

/**
 * Wrapper for an int value, with parsing, formatting and bit operations.
 */
public final class Integer extends Number implements Comparable<Integer> {
    public static final Class<Integer> TYPE = (Class<Integer>) Primitives.of("int");

    public static final int MIN_VALUE = 0x80000000;
    public static final int MAX_VALUE = 0x7fffffff;

    private final int value;

    public Integer(int value) { this.value = value; }

    public static Integer valueOf(int i) { return new Integer(i); }
    public static Integer valueOf(String s) { return new Integer(parseInt(s)); }

    public static String toString(int i) { return String.valueOf(i); }

    private static final char[] UNSIGNED_DIGITS = "0123456789abcdef".toCharArray();

    // The unsigned value of i in a radix that is a power of two (1 << shift).
    private static String toUnsignedString(int i, int shift) {
        char[] buf = new char[32];
        int pos = 32;
        int mask = (1 << shift) - 1;
        do {
            buf[--pos] = UNSIGNED_DIGITS[i & mask];
            i >>>= shift;
        } while (i != 0);
        return new String(buf, pos, 32 - pos);
    }

    public static String toHexString(int i) { return toUnsignedString(i, 4); }

    public static String toOctalString(int i) { return toUnsignedString(i, 3); }

    public static String toBinaryString(int i) { return toUnsignedString(i, 1); }

    public static int compare(int x, int y) { return x < y ? -1 : (x == y ? 0 : 1); }

    public static int parseInt(String s) {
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
        // Accumulate negatively so MIN_VALUE can be parsed (same scheme as the JDK).
        int limit = negative ? MIN_VALUE : -MAX_VALUE;
        int multmin = limit / 10;
        int result = 0;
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

    public int intValue() { return value; }

    public String toString() { return String.valueOf(value); }

    public int hashCode() { return value; }

    public boolean equals(Object o) {
        return o instanceof Integer && ((Integer) o).value == value;
    }

    public int compareTo(Integer other) { return compare(value, other.value); }

    public static int parseInt(String s, int radix) {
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
        int limit = negative ? MIN_VALUE : -MAX_VALUE;
        int multmin = limit / radix;
        int result = 0;
        for (; i < len; i++) {
            int digit = Character.digit(s.charAt(i), radix);
            if (digit < 0 || result < multmin) throw new NumberFormatException(s);
            result *= radix;
            if (result < limit + digit) throw new NumberFormatException(s);
            result -= digit;
        }
        return negative ? result : -result;
    }

    public static int bitCount(int i) {
        i = i - ((i >>> 1) & 0x55555555);
        i = (i & 0x33333333) + ((i >>> 2) & 0x33333333);
        i = (i + (i >>> 4)) & 0x0f0f0f0f;
        i = i + (i >>> 8);
        i = i + (i >>> 16);
        return i & 0x3f;
    }

    public static int numberOfLeadingZeros(int i) {
        if (i <= 0) return i == 0 ? 32 : 0;
        int n = 31;
        if (i >= 1 << 16) { n -= 16; i >>>= 16; }
        if (i >= 1 << 8) { n -= 8; i >>>= 8; }
        if (i >= 1 << 4) { n -= 4; i >>>= 4; }
        if (i >= 1 << 2) { n -= 2; i >>>= 2; }
        return n - (i >>> 1);
    }

    public static int numberOfTrailingZeros(int i) {
        if (i == 0) return 32;
        int n = 0;
        while ((i & 1) == 0) {
            i >>>= 1;
            n++;
        }
        return n;
    }

    public static int highestOneBit(int i) {
        return i & (MIN_VALUE >>> numberOfLeadingZeros(i));
    }

    public static int signum(int i) {
        return (i >> 31) | (-i >>> 31);
    }

    public static int rotateLeft(int i, int distance) {
        return (i << distance) | (i >>> -distance);
    }

    public static int rotateRight(int i, int distance) {
        return (i >>> distance) | (i << -distance);
    }

    public long longValue() { return value; }

    public float floatValue() { return value; }

    public double doubleValue() { return value; }

    // The value of the system property, or the default when it is missing or not a number.
    public static Integer getInteger(String nm) {
        return getInteger(nm, (Integer) null);
    }

    public static Integer getInteger(String nm, int val) {
        return getInteger(nm, Integer.valueOf(val));
    }

    public static Integer getInteger(String nm, Integer val) {
        String v = null;
        if (nm != null && !nm.isEmpty()) v = System.getProperty(nm);
        if (v != null) {
            try {
                return Integer.valueOf(decode(v));
            } catch (NumberFormatException e) {
                // the default is used
            }
        }
        return val;
    }

    // Decodes a decimal, hexadecimal (0x, 0X, #) or octal (leading 0) number with an optional sign.
    public static Integer decode(String nm) throws NumberFormatException {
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
        int magnitude = Integer.parseInt(digits, radix);
        return Integer.valueOf(negative ? -magnitude : magnitude);
    }
    // Java 8: the binary operators for stream reductions.
    public static int sum(int a, int b) {
        return a + b;
    }

    public static int max(int a, int b) {
        return Math.max(a, b);
    }

    public static int min(int a, int b) {
        return Math.min(a, b);
    }
}
