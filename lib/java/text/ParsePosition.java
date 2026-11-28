package java.text;

// A position in a string during parsing (the java.text.ParsePosition API).
/**
 * The position at which a parse starts and ends.
 */
public class ParsePosition {
    private int index;
    private int errorIndex = -1;

    public ParsePosition(int index) {
        this.index = index;
    }

    public int getIndex() { return index; }

    public void setIndex(int index) { this.index = index; }

    public int getErrorIndex() { return errorIndex; }

    public void setErrorIndex(int ei) { errorIndex = ei; }

    public boolean equals(Object obj) {
        if (!(obj instanceof ParsePosition)) return false;
        ParsePosition other = (ParsePosition) obj;
        return index == other.index && errorIndex == other.errorIndex;
    }

    public int hashCode() {
        return (errorIndex << 16) | index;
    }

    public String toString() {
        return getClass().getName() + "[index=" + index + ",errorIndex=" + errorIndex + ']';
    }
}
