package java.lang;

// Character classification and conversion. Unicode data is included for Basic
// Latin, Latin-1 Supplement, Latin Extended-A, Greek, Cyrillic, combining marks,
// surrogates and private use. Other scripts are classified coarsely (letters
// are OTHER_LETTER and have no case mapping). This is TinyJVM's own
// implementation, not the full Unicode Character Database.
/**
 * Wrapper for a char value, with static methods for classifying and converting characters.
 */
public final class Character implements Comparable<Character> {
    public static final Class<Character> TYPE = (Class<Character>) Primitives.of("char");
    public static final int MIN_RADIX = 2;
    public static final int MAX_RADIX = 36;
    public static final char MIN_VALUE = '\u0000';
    public static final char MAX_VALUE = '\uFFFF';
    public static final int MIN_CODE_POINT = 0x000000;
    public static final int MAX_CODE_POINT = 0X10FFFF;
    public static final int MIN_SUPPLEMENTARY_CODE_POINT = 0x010000;
    public static final char MIN_HIGH_SURROGATE = '\uD800';
    public static final char MAX_HIGH_SURROGATE = '\uDBFF';
    public static final char MIN_LOW_SURROGATE = '\uDC00';
    public static final char MAX_LOW_SURROGATE = '\uDFFF';
    public static final char MIN_SURROGATE = MIN_HIGH_SURROGATE;
    public static final char MAX_SURROGATE = MAX_LOW_SURROGATE;
    public static final int MIN_SUPPLEMENTARY_CODE_POINT_CHARS = 2;

    // General categories (JDK values).
    public static final byte UNASSIGNED = 0;
    public static final byte UPPERCASE_LETTER = 1;
    public static final byte LOWERCASE_LETTER = 2;
    public static final byte TITLECASE_LETTER = 3;
    public static final byte MODIFIER_LETTER = 4;
    public static final byte OTHER_LETTER = 5;
    public static final byte NON_SPACING_MARK = 6;
    public static final byte ENCLOSING_MARK = 7;
    public static final byte COMBINING_SPACING_MARK = 8;
    public static final byte DECIMAL_DIGIT_NUMBER = 9;
    public static final byte LETTER_NUMBER = 10;
    public static final byte OTHER_NUMBER = 11;
    public static final byte SPACE_SEPARATOR = 12;
    public static final byte LINE_SEPARATOR = 13;
    public static final byte PARAGRAPH_SEPARATOR = 14;
    public static final byte CONTROL = 15;
    public static final byte FORMAT = 16;
    public static final byte PRIVATE_USE = 18;
    public static final byte SURROGATE = 19;
    public static final byte DASH_PUNCTUATION = 20;
    public static final byte START_PUNCTUATION = 21;
    public static final byte END_PUNCTUATION = 22;
    public static final byte CONNECTOR_PUNCTUATION = 23;
    public static final byte OTHER_PUNCTUATION = 24;
    public static final byte MATH_SYMBOL = 25;
    public static final byte CURRENCY_SYMBOL = 26;
    public static final byte MODIFIER_SYMBOL = 27;
    public static final byte OTHER_SYMBOL = 28;
    public static final byte INITIAL_QUOTE_PUNCTUATION = 29;
    public static final byte FINAL_QUOTE_PUNCTUATION = 30;

    private final char value;

    public Character(char value) {
        this.value = value;
    }

    public static Character valueOf(char c) {
        return new Character(c);
    }

    public char charValue() {
        return value;
    }

    public String toString() {
        return String.valueOf(value);
    }

    public static String toString(char c) {
        return String.valueOf(c);
    }

    public static String toString(int codePoint) {
        return new String(toChars(codePoint));
    }

    public int hashCode() {
        return (int) value;
    }

    public boolean equals(Object o) {
        return o instanceof Character && ((Character) o).value == value;
    }

    public int compareTo(Character other) {
        return value - other.value;
    }

    // ---- code points and surrogates ---------------------------------------
    public static boolean isValidCodePoint(int codePoint) {
        return codePoint >= MIN_CODE_POINT && codePoint <= MAX_CODE_POINT;
    }

    public static boolean isBmpCodePoint(int codePoint) {
        return codePoint >>> 16 == 0;
    }

    public static boolean isSupplementaryCodePoint(int codePoint) {
        return codePoint >= MIN_SUPPLEMENTARY_CODE_POINT && codePoint <= MAX_CODE_POINT;
    }

    public static boolean isHighSurrogate(char ch) {
        return ch >= MIN_HIGH_SURROGATE && ch <= MAX_HIGH_SURROGATE;
    }

    public static boolean isLowSurrogate(char ch) {
        return ch >= MIN_LOW_SURROGATE && ch <= MAX_LOW_SURROGATE;
    }

    public static boolean isSurrogate(char ch) {
        return ch >= MIN_SURROGATE && ch <= MAX_SURROGATE;
    }

    public static boolean isSurrogatePair(char high, char low) {
        return isHighSurrogate(high) && isLowSurrogate(low);
    }

    public static int charCount(int codePoint) {
        return codePoint >= MIN_SUPPLEMENTARY_CODE_POINT ? 2 : 1;
    }

    public static int toCodePoint(char high, char low) {
        return ((high << 10) + low) + (MIN_SUPPLEMENTARY_CODE_POINT - (MIN_HIGH_SURROGATE << 10) - MIN_LOW_SURROGATE);
    }

    public static char highSurrogate(int codePoint) {
        return (char) ((codePoint >>> 10) + (MIN_HIGH_SURROGATE - (MIN_SUPPLEMENTARY_CODE_POINT >>> 10)));
    }

    public static char lowSurrogate(int codePoint) {
        return (char) ((codePoint & 0x3ff) + MIN_LOW_SURROGATE);
    }

    public static char[] toChars(int codePoint) {
        if (!isValidCodePoint(codePoint)) throw new IllegalArgumentException("Not a valid Unicode code point");
        if (isBmpCodePoint(codePoint)) return new char[] {(char) codePoint};
        return new char[] {highSurrogate(codePoint), lowSurrogate(codePoint)};
    }

    public static int codePointAt(CharSequence seq, int index) {
        char c1 = seq.charAt(index);
        if (isHighSurrogate(c1) && index + 1 < seq.length()) {
            char c2 = seq.charAt(index + 1);
            if (isLowSurrogate(c2)) return toCodePoint(c1, c2);
        }
        return c1;
    }

    public static int codePointAt(char[] a, int index) {
        char c1 = a[index];
        if (isHighSurrogate(c1) && index + 1 < a.length) {
            char c2 = a[index + 1];
            if (isLowSurrogate(c2)) return toCodePoint(c1, c2);
        }
        return c1;
    }

    // ---- general category -------------------------------------------------
    public static int getType(int cp) {
        if (cp < 0 || cp > MAX_CODE_POINT) return UNASSIGNED;
        if (cp < 0x80) {
            if (cp >= 'A' && cp <= 'Z') return UPPERCASE_LETTER;
            if (cp >= 'a' && cp <= 'z') return LOWERCASE_LETTER;
            if (cp >= '0' && cp <= '9') return DECIMAL_DIGIT_NUMBER;
            if (cp == ' ') return SPACE_SEPARATOR;
            if (cp < 0x20 || cp == 0x7F) return CONTROL;
            if (cp == '_') return CONNECTOR_PUNCTUATION;
            if (cp == '-') return DASH_PUNCTUATION;
            if (cp == '(' || cp == '[' || cp == '{') return START_PUNCTUATION;
            if (cp == ')' || cp == ']' || cp == '}') return END_PUNCTUATION;
            if (cp == '+' || cp == '<' || cp == '=' || cp == '>' || cp == '|' || cp == '~') return MATH_SYMBOL;
            if (cp == '$') return CURRENCY_SYMBOL;
            if (cp == '^' || cp == '`') return MODIFIER_SYMBOL;
            return OTHER_PUNCTUATION;
        }
        if (cp < 0x100) {
            if (cp <= 0x9F) return CONTROL;
            if (cp == 0xA0) return SPACE_SEPARATOR;
            if (cp == 0xA2 || cp == 0xA3 || cp == 0xA4 || cp == 0xA5) return CURRENCY_SYMBOL;
            if (cp == 0xA8 || cp == 0xAF || cp == 0xB4 || cp == 0xB8) return MODIFIER_SYMBOL;
            if (cp == 0xA6 || cp == 0xA9 || cp == 0xAE || cp == 0xB0) return OTHER_SYMBOL;
            if (cp == 0xAB) return INITIAL_QUOTE_PUNCTUATION;
            if (cp == 0xBB) return FINAL_QUOTE_PUNCTUATION;
            if (cp == 0xAD) return FORMAT;
            if (cp == 0xAA || cp == 0xBA) return OTHER_LETTER;
            if (cp == 0xB5) return LOWERCASE_LETTER;
            if (cp == 0xB2 || cp == 0xB3 || cp == 0xB9 || (cp >= 0xBC && cp <= 0xBE)) return OTHER_NUMBER;
            if (cp == 0xD7 || cp == 0xF7 || cp == 0xAC || cp == 0xB1) return MATH_SYMBOL;
            if (cp >= 0xC0 && cp <= 0xDE) return UPPERCASE_LETTER;
            if (cp >= 0xDF && cp <= 0xFF) return LOWERCASE_LETTER;
            return OTHER_PUNCTUATION;
        }
        if (cp < 0x180) return (cp & 1) == 0 ? UPPERCASE_LETTER : LOWERCASE_LETTER;
        if (cp >= 0x300 && cp <= 0x36F) return NON_SPACING_MARK;
        if (cp >= 0x370 && cp <= 0x3FF) {
            if (cp >= 0x391 && cp <= 0x3A9) return UPPERCASE_LETTER;
            if (cp >= 0x3B1 && cp <= 0x3C9) return LOWERCASE_LETTER;
            return OTHER_LETTER;
        }
        if (cp >= 0x400 && cp <= 0x4FF) {
            if (cp <= 0x42F) return UPPERCASE_LETTER;
            if (cp <= 0x45F) return LOWERCASE_LETTER;
            return UPPERCASE_LETTER;
        }
        if (cp >= 0xD800 && cp <= 0xDFFF) return SURROGATE;
        if (cp >= 0xE000 && cp <= 0xF8FF) return PRIVATE_USE;
        if (cp == 0x2028) return LINE_SEPARATOR;
        if (cp == 0x2029) return PARAGRAPH_SEPARATOR;
        if (cp >= 0x2000 && cp <= 0x200A) return SPACE_SEPARATOR;
        if (cp >= 0x2010 && cp <= 0x2015) return DASH_PUNCTUATION;
        if (cp >= 0x2000 && cp <= 0x2BFF) return OTHER_SYMBOL;
        if (cp >= 0x0180 && cp <= 0x1FFF) return OTHER_LETTER;
        if (cp >= 0x3040 && cp <= 0x9FFF) return OTHER_LETTER;
        if (cp >= 0xAC00 && cp <= 0xD7A3) return OTHER_LETTER;
        if (cp >= 0x10000 && cp <= 0x10FFFF) return OTHER_LETTER;
        return UNASSIGNED;
    }

    public static int getType(char ch) {
        return getType((int) ch);
    }

    public static boolean isDefined(int cp) { return getType(cp) != UNASSIGNED; }
    public static boolean isDefined(char ch) { return isDefined((int) ch); }

    public static boolean isLetter(int cp) {
        int t = getType(cp);
        return t >= UPPERCASE_LETTER && t <= OTHER_LETTER;
    }
    public static boolean isLetter(char ch) { return isLetter((int) ch); }

    public static boolean isDigit(int cp) { return getType(cp) == DECIMAL_DIGIT_NUMBER; }
    public static boolean isDigit(char ch) { return isDigit((int) ch); }

    public static boolean isLetterOrDigit(int cp) { return isLetter(cp) || isDigit(cp); }
    public static boolean isLetterOrDigit(char ch) { return isLetterOrDigit((int) ch); }

    public static boolean isUpperCase(int cp) { return getType(cp) == UPPERCASE_LETTER; }
    public static boolean isUpperCase(char ch) { return isUpperCase((int) ch); }

    public static boolean isLowerCase(int cp) { return getType(cp) == LOWERCASE_LETTER; }
    public static boolean isLowerCase(char ch) { return isLowerCase((int) ch); }

    public static boolean isTitleCase(int cp) { return getType(cp) == TITLECASE_LETTER; }
    public static boolean isTitleCase(char ch) { return isTitleCase((int) ch); }

    public static boolean isSpaceChar(int cp) {
        int t = getType(cp);
        return t == SPACE_SEPARATOR || t == LINE_SEPARATOR || t == PARAGRAPH_SEPARATOR;
    }
    public static boolean isSpaceChar(char ch) { return isSpaceChar((int) ch); }

    public static boolean isWhitespace(int cp) {
        if (cp == 0xA0 || cp == 0x2007 || cp == 0x202F) return false;
        if (cp == ' ' || (cp >= 9 && cp <= 13) || (cp >= 0x1C && cp <= 0x1F)) return true;
        return isSpaceChar(cp);
    }
    public static boolean isWhitespace(char ch) { return isWhitespace((int) ch); }

    public static boolean isISOControl(int cp) {
        return (cp >= 0 && cp <= 0x1F) || (cp >= 0x7F && cp <= 0x9F);
    }
    public static boolean isISOControl(char ch) { return isISOControl((int) ch); }

    public static boolean isMirrored(int cp) {
        return cp == '(' || cp == ')' || cp == '<' || cp == '>' || cp == '[' || cp == ']'
                || cp == '{' || cp == '}' || cp == 0xAB || cp == 0xBB;
    }
    public static boolean isMirrored(char ch) { return isMirrored((int) ch); }

    public static boolean isIdentifierIgnorable(int cp) {
        return (cp >= 0 && cp <= 8) || (cp >= 0xE && cp <= 0x1B) || (cp >= 0x7F && cp <= 0x9F)
                || getType(cp) == FORMAT;
    }
    public static boolean isIdentifierIgnorable(char ch) { return isIdentifierIgnorable((int) ch); }

    public static boolean isJavaIdentifierStart(int cp) {
        int t = getType(cp);
        return isLetter(cp) || t == CURRENCY_SYMBOL || t == CONNECTOR_PUNCTUATION || t == LETTER_NUMBER;
    }
    public static boolean isJavaIdentifierStart(char ch) { return isJavaIdentifierStart((int) ch); }

    public static boolean isJavaIdentifierPart(int cp) {
        int t = getType(cp);
        return isJavaIdentifierStart(cp) || isDigit(cp) || t == NON_SPACING_MARK || t == COMBINING_SPACING_MARK
                || t == ENCLOSING_MARK || isIdentifierIgnorable(cp);
    }
    public static boolean isJavaIdentifierPart(char ch) { return isJavaIdentifierPart((int) ch); }

    public static boolean isUnicodeIdentifierStart(int cp) { return isLetter(cp) || getType(cp) == LETTER_NUMBER; }
    public static boolean isUnicodeIdentifierStart(char ch) { return isUnicodeIdentifierStart((int) ch); }

    public static boolean isUnicodeIdentifierPart(int cp) {
        int t = getType(cp);
        return isUnicodeIdentifierStart(cp) || t == CONNECTOR_PUNCTUATION || isDigit(cp)
                || t == NON_SPACING_MARK || t == COMBINING_SPACING_MARK || isIdentifierIgnorable(cp);
    }
    public static boolean isUnicodeIdentifierPart(char ch) { return isUnicodeIdentifierPart((int) ch); }

    // ---- case mapping -----------------------------------------------------
    public static int toLowerCase(int cp) {
        if (cp >= 'A' && cp <= 'Z') return cp + 32;
        if (cp < 0x80) return cp;
        if (cp >= 0xC0 && cp <= 0xDE && cp != 0xD7) return cp + 32;
        if (cp >= 0x100 && cp < 0x180 && (cp & 1) == 0 && cp != 0x130) return cp + 1;
        if (cp >= 0x391 && cp <= 0x3A9 && cp != 0x3A2) return cp + 32;
        if (cp >= 0x410 && cp <= 0x42F) return cp + 32;
        if (cp >= 0x400 && cp <= 0x40F) return cp + 80;
        return cp;
    }
    public static char toLowerCase(char ch) { return (char) toLowerCase((int) ch); }

    public static int toUpperCase(int cp) {
        if (cp >= 'a' && cp <= 'z') return cp - 32;
        if (cp < 0x80) return cp;
        if (cp >= 0xE0 && cp <= 0xFE && cp != 0xF7) return cp - 32;
        if (cp >= 0x100 && cp < 0x180 && (cp & 1) == 1 && cp != 0x131) return cp - 1;
        if (cp >= 0x3B1 && cp <= 0x3C9 && cp != 0x3C2) return cp - 32;
        if (cp >= 0x430 && cp <= 0x44F) return cp - 32;
        if (cp >= 0x450 && cp <= 0x45F) return cp - 80;
        return cp;
    }
    public static char toUpperCase(char ch) { return (char) toUpperCase((int) ch); }

    public static int toTitleCase(int cp) { return toUpperCase(cp); }
    public static char toTitleCase(char ch) { return toUpperCase(ch); }

    // ---- digits -----------------------------------------------------------
    public static int digit(int cp, int radix) {
        if (radix < MIN_RADIX || radix > MAX_RADIX) return -1;
        int value;
        if (cp >= '0' && cp <= '9') value = cp - '0';
        else if (cp >= 'a' && cp <= 'z') value = cp - 'a' + 10;
        else if (cp >= 'A' && cp <= 'Z') value = cp - 'A' + 10;
        else return -1;
        return value < radix ? value : -1;
    }
    public static int digit(char ch, int radix) { return digit((int) ch, radix); }

    public static char forDigit(int digit, int radix) {
        if (digit >= radix || digit < 0 || radix < MIN_RADIX || radix > MAX_RADIX) return '\0';
        return digit < 10 ? (char) ('0' + digit) : (char) ('a' - 10 + digit);
    }

    public static int getNumericValue(int cp) { return digit(cp, 36); }
    public static int getNumericValue(char ch) { return digit((int) ch, 36); }

    public static boolean isDefined(int cp, int unused) { return isDefined(cp); }

    // The difference of two chars, as in the JDK.
    public static int compare(char x, char y) {
        return x - y;
    }

    // The number of code points in [begin, end): a surrogate pair is one code point.
    public static int codePointCount(CharSequence seq, int beginIndex, int endIndex) {
        if (beginIndex < 0 || endIndex > seq.length() || beginIndex > endIndex) {
            throw new IndexOutOfBoundsException();
        }
        int n = 0;
        for (int i = beginIndex; i < endIndex; i++) {
            n++;
            if (isHighSurrogate(seq.charAt(i)) && i + 1 < endIndex && isLowSurrogate(seq.charAt(i + 1))) {
                i++;
            }
        }
        return n;
    }

    public static int codePointCount(char[] a, int offset, int count) {
        if (count > a.length - offset || offset < 0 || count < 0) {
            throw new IndexOutOfBoundsException();
        }
        return codePointCount(new String(a, offset, count), 0, count);
    }
}
