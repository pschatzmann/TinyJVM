package java.nio;

// A char buffer over an array: the JDK 8 signatures of java.nio.CharBuffer.
public abstract class CharBuffer extends Buffer implements Comparable<CharBuffer>, CharSequence, Appendable, Readable {
    final char[] hb;
    final int offset;
    final boolean readOnly;

    CharBuffer(int mark, int position, int limit, int capacity, char[] hb, int offset, boolean readOnly) {
        super(mark, position, limit, capacity);
        this.hb = hb;
        this.offset = offset;
        this.readOnly = readOnly;
    }

    public static CharBuffer allocate(int capacity) {
        if (capacity < 0) throw new IllegalArgumentException("capacity < 0: " + capacity);
        return new HeapCharBuffer(new char[capacity], -1, 0, capacity, capacity, 0, false);
    }

    public static CharBuffer wrap(char[] array, int offset, int length) {
        if (offset < 0 || length < 0 || offset > array.length - length) throw new IndexOutOfBoundsException();
        return new HeapCharBuffer(array, -1, offset, offset + length, array.length, 0, false);
    }

    public static CharBuffer wrap(char[] array) {
        return wrap(array, 0, array.length);
    }

    public char get() {
        return hb[offset + nextGetIndex(1)];
    }

    public char get(int index) {
        checkIndex(index, 1);
        return hb[offset + index];
    }

    public CharBuffer get(char[] dst, int off, int length) {
        checkBounds(off, length, dst.length);
        if (length > remaining()) throw new BufferUnderflowException();
        for (int i = 0; i < length; i++) dst[off + i] = get();
        return this;
    }

    public CharBuffer get(char[] dst) {
        return get(dst, 0, dst.length);
    }

    private void checkWritable() {
        if (readOnly) throw new ReadOnlyBufferException();
    }

    public CharBuffer put(char x) {
        checkWritable();
        hb[offset + nextPutIndex(1)] = x;
        return this;
    }

    public CharBuffer put(int index, char x) {
        checkWritable();
        checkIndex(index, 1);
        hb[offset + index] = x;
        return this;
    }

    public CharBuffer put(char[] src, int off, int length) {
        checkWritable();
        checkBounds(off, length, src.length);
        if (length > remaining()) throw new BufferOverflowException();
        for (int i = 0; i < length; i++) put(src[off + i]);
        return this;
    }

    public final CharBuffer put(char[] src) {
        return put(src, 0, src.length);
    }

    public CharBuffer put(CharBuffer src) {
        if (src == this) throw new IllegalArgumentException("source is this buffer");
        checkWritable();
        int n = src.remaining();
        if (n > remaining()) throw new BufferOverflowException();
        for (int i = 0; i < n; i++) put(src.get());
        return this;
    }

    public final boolean hasArray() {
        return !readOnly;
    }

    public final char[] array() {
        if (readOnly) throw new ReadOnlyBufferException();
        return hb;
    }

    public final int arrayOffset() {
        if (readOnly) throw new ReadOnlyBufferException();
        return offset;
    }

    public boolean isReadOnly() {
        return readOnly;
    }

    public boolean isDirect() {
        return false;
    }

    public CharBuffer slice() {
        int rem = remaining();
        return new HeapCharBuffer(hb, -1, 0, rem, rem, offset + position, readOnly);
    }

    public CharBuffer duplicate() {
        return new HeapCharBuffer(hb, mark, position, limit, capacity, offset, readOnly);
    }

    public CharBuffer asReadOnlyBuffer() {
        return new HeapCharBuffer(hb, mark, position, limit, capacity, offset, true);
    }

    public CharBuffer compact() {
        checkWritable();
        int rem = remaining();
        for (int i = 0; i < rem; i++) hb[offset + i] = hb[offset + position + i];
        position = rem;
        limit = capacity;
        mark = -1;
        return this;
    }

    public int hashCode() {
        int h = 1;
        for (int i = limit - 1; i >= position; i--) h = 31 * h + (int) get(i);
        return h;
    }

    public boolean equals(Object ob) {
        if (this == ob) return true;
        if (!(ob instanceof CharBuffer)) return false;
        CharBuffer that = (CharBuffer) ob;
        int size = remaining();
        if (size != that.remaining()) return false;
        for (int i = 0; i < size; i++) {
            char a = get(position + i), b = that.get(that.position + i);
            if (!(a == b)) return false;
        }
        return true;
    }

    public int compareTo(CharBuffer that) {
        int n = Math.min(remaining(), that.remaining());
        for (int i = 0; i < n; i++) {
            char a = get(position + i), b = that.get(that.position + i);
            int c = Character.compare(a, b);
            if (c != 0) return c;
        }
        return remaining() - that.remaining();
    }


    // The CharSequence view: the remaining characters.
    public int length() {
        return remaining();
    }

    public char charAt(int index) {
        return get(position + checkRelative(index));
    }

    private int checkRelative(int index) {
        if (index < 0 || index >= remaining()) throw new IndexOutOfBoundsException("index " + index);
        return index;
    }

    public CharBuffer subSequence(int start, int end) {
        if (start < 0 || end > remaining() || start > end) throw new IndexOutOfBoundsException();
        CharBuffer sub = duplicate();
        sub.position = position + start;
        sub.limit = position + end;
        return sub;
    }

    public CharBuffer append(CharSequence csq) {
        return put(String.valueOf(csq));
    }

    public CharBuffer append(CharSequence csq, int start, int end) {
        return put(String.valueOf(csq).substring(start, end));
    }

    public CharBuffer append(char c) {
        return put(c);
    }

    public int read(CharBuffer target) {
        int n = Math.min(remaining(), target.remaining());
        if (n == 0) return remaining() == 0 ? -1 : 0;
        for (int i = 0; i < n; i++) target.put(get());
        return n;
    }

    // The characters from the position to the limit, as a string.
    public String toString() {
        return new String(hb, offset + position, remaining());
    }

    // A read-only buffer holding the characters of a sequence.
    public static CharBuffer wrap(CharSequence csq) {
        return wrap(csq, 0, csq.length());
    }

    public static CharBuffer wrap(CharSequence csq, int start, int end) {
        if (start < 0 || end > csq.length() || start > end) throw new IndexOutOfBoundsException();
        char[] chars = csq.toString().substring(start, end).toCharArray();
        return new HeapCharBuffer(chars, -1, 0, chars.length, chars.length, 0, true);
    }

    public CharBuffer put(String src) {
        return put(src, 0, src.length());
    }

    public CharBuffer put(String src, int start, int end) {
        checkWritable();
        if (end - start > remaining()) throw new BufferOverflowException();
        for (int i = start; i < end; i++) put(src.charAt(i));
        return this;
    }

}
