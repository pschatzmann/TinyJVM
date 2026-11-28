package java.lang;

/**
 * Wrapper for a boolean value, with parsing and constants TRUE and FALSE.
 */
public final class Boolean implements Comparable<Boolean> {
    public static final Class<Boolean> TYPE = (Class<Boolean>) Primitives.of("boolean");

    public static final Boolean TRUE = new Boolean(true);
    public static final Boolean FALSE = new Boolean(false);

    private final boolean value;

    public Boolean(boolean value) { this.value = value; }

    public static Boolean valueOf(boolean b) { return b ? TRUE : FALSE; }

    public static String toString(boolean b) { return String.valueOf(b); }

    // "true" in any case is true; anything else (including null) is false (java.lang.Boolean).
    public static boolean parseBoolean(String s) { return s != null && s.equalsIgnoreCase("true"); }

    public static Boolean valueOf(String s) { return parseBoolean(s) ? TRUE : FALSE; }

    public static int hashCode(boolean value) { return value ? 1231 : 1237; }

    public static int compare(boolean x, boolean y) { return x == y ? 0 : (x ? 1 : -1); }

    public static boolean logicalAnd(boolean a, boolean b) { return a && b; }

    public static boolean logicalOr(boolean a, boolean b) { return a || b; }

    public static boolean logicalXor(boolean a, boolean b) { return a ^ b; }

    public static boolean getBoolean(String name) {
        String v = null;
        if (name != null && !name.isEmpty()) v = System.getProperty(name);
        return v != null && v.equalsIgnoreCase("true");
    }

    public boolean booleanValue() { return value; }

    public String toString() { return String.valueOf(value); }

    public int hashCode() { return value ? 1231 : 1237; }

    public boolean equals(Object o) {
        return o instanceof Boolean && ((Boolean) o).value == value;
    }

    public int compareTo(Boolean other) {
        return value == other.value ? 0 : (value ? 1 : -1);
    }
}
