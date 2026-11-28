package java.text;

// Unicode normalization (java.text.Normalizer). Only ASCII text is supported: for it every form gives the text
// unchanged. Text with other characters needs the composition and decomposition tables, which are not included,
// so it is rejected rather than returned unnormalized.
/**
 * Converts text to a Unicode normalization form. Only ASCII text is supported.
 */
public final class Normalizer {
    private Normalizer() {
    }

    public enum Form {
        NFD, NFC, NFKD, NFKC
    }

    public static String normalize(CharSequence src, Form form) {
        if (src == null || form == null) throw new NullPointerException();
        requireAscii(src);
        return src.toString();
    }

    public static boolean isNormalized(CharSequence src, Form form) {
        if (src == null || form == null) throw new NullPointerException();
        requireAscii(src);
        return true;
    }

    private static void requireAscii(CharSequence src) {
        for (int i = 0; i < src.length(); i++) {
            if (src.charAt(i) >= 0x80) {
                throw new UnsupportedOperationException("Normalization of non-ASCII text is not supported");
            }
        }
    }
}
