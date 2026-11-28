package java.net;

// Internationalized domain names (java.net.IDN). Only ASCII names are converted: they are returned unchanged.
/**
 * Converts internationalized domain names to and from their ASCII form.
 */
public final class IDN {
    public static final int ALLOW_UNASSIGNED = 0x01;
    public static final int USE_STD3_ASCII_RULES = 0x02;

    private IDN() {
    }

    public static String toASCII(String input) {
        return input;
    }

    public static String toASCII(String input, int flag) {
        return input;
    }

    public static String toUnicode(String input) {
        return input;
    }

    public static String toUnicode(String input, int flag) {
        return input;
    }
}
