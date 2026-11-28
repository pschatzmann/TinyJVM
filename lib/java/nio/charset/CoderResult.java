package java.nio.charset;

// The result of a decode or encode step (java.nio.charset.CoderResult).
public class CoderResult {
    public static final CoderResult UNDERFLOW = new CoderResult(0, 0);
    public static final CoderResult OVERFLOW = new CoderResult(1, 0);

    private final int type;
    private final int length;

    private CoderResult(int type, int length) {
        this.type = type;
        this.length = length;
    }

    public static CoderResult malformedForLength(int length) {
        return new CoderResult(2, length);
    }

    public static CoderResult unmappableForLength(int length) {
        return new CoderResult(3, length);
    }

    public boolean isUnderflow() {
        return type == 0;
    }

    public boolean isOverflow() {
        return type == 1;
    }

    public boolean isError() {
        return type >= 2;
    }

    public boolean isMalformed() {
        return type == 2;
    }

    public boolean isUnmappable() {
        return type == 3;
    }

    public int length() {
        if (!isError()) throw new UnsupportedOperationException();
        return length;
    }

    public void throwException() throws CharacterCodingException {
        if (type == 2) throw new MalformedInputException(length);
        if (type == 3) throw new UnmappableCharacterException(length);
        if (type == 0) throw new CharacterCodingException();
        throw new IllegalStateException("overflow");
    }

    public String toString() {
        String[] names = {"UNDERFLOW", "OVERFLOW", "MALFORMED", "UNMAPPABLE"};
        return isError() ? names[type] + "[" + length + "]" : names[type];
    }
}
