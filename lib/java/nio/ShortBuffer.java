package java.nio;

// A short buffer over an array: the JDK 8 signatures of java.nio.ShortBuffer.
public abstract class ShortBuffer extends Buffer implements Comparable<ShortBuffer> {
    final short[] hb;
    final int offset;
    final boolean readOnly;

    ShortBuffer(int mark, int position, int limit, int capacity, short[] hb, int offset, boolean readOnly) {
        super(mark, position, limit, capacity);
        this.hb = hb;
        this.offset = offset;
        this.readOnly = readOnly;
    }

    public static ShortBuffer allocate(int capacity) {
        if (capacity < 0) throw new IllegalArgumentException("capacity < 0: " + capacity);
        return new HeapShortBuffer(new short[capacity], -1, 0, capacity, capacity, 0, false);
    }

    public static ShortBuffer wrap(short[] array, int offset, int length) {
        if (offset < 0 || length < 0 || offset > array.length - length) throw new IndexOutOfBoundsException();
        return new HeapShortBuffer(array, -1, offset, offset + length, array.length, 0, false);
    }

    public static ShortBuffer wrap(short[] array) {
        return wrap(array, 0, array.length);
    }

    public short get() {
        return hb[offset + nextGetIndex(1)];
    }

    public short get(int index) {
        checkIndex(index, 1);
        return hb[offset + index];
    }

    public ShortBuffer get(short[] dst, int off, int length) {
        checkBounds(off, length, dst.length);
        if (length > remaining()) throw new BufferUnderflowException();
        for (int i = 0; i < length; i++) dst[off + i] = get();
        return this;
    }

    public ShortBuffer get(short[] dst) {
        return get(dst, 0, dst.length);
    }

    private void checkWritable() {
        if (readOnly) throw new ReadOnlyBufferException();
    }

    public ShortBuffer put(short x) {
        checkWritable();
        hb[offset + nextPutIndex(1)] = x;
        return this;
    }

    public ShortBuffer put(int index, short x) {
        checkWritable();
        checkIndex(index, 1);
        hb[offset + index] = x;
        return this;
    }

    public ShortBuffer put(short[] src, int off, int length) {
        checkWritable();
        checkBounds(off, length, src.length);
        if (length > remaining()) throw new BufferOverflowException();
        for (int i = 0; i < length; i++) put(src[off + i]);
        return this;
    }

    public final ShortBuffer put(short[] src) {
        return put(src, 0, src.length);
    }

    public ShortBuffer put(ShortBuffer src) {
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

    public final short[] array() {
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

    public ShortBuffer slice() {
        int rem = remaining();
        return new HeapShortBuffer(hb, -1, 0, rem, rem, offset + position, readOnly);
    }

    public ShortBuffer duplicate() {
        return new HeapShortBuffer(hb, mark, position, limit, capacity, offset, readOnly);
    }

    public ShortBuffer asReadOnlyBuffer() {
        return new HeapShortBuffer(hb, mark, position, limit, capacity, offset, true);
    }

    public ShortBuffer compact() {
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
        if (!(ob instanceof ShortBuffer)) return false;
        ShortBuffer that = (ShortBuffer) ob;
        int size = remaining();
        if (size != that.remaining()) return false;
        for (int i = 0; i < size; i++) {
            short a = get(position + i), b = that.get(that.position + i);
            if (!(a == b)) return false;
        }
        return true;
    }

    public int compareTo(ShortBuffer that) {
        int n = Math.min(remaining(), that.remaining());
        for (int i = 0; i < n; i++) {
            short a = get(position + i), b = that.get(that.position + i);
            int c = Short.compare(a, b);
            if (c != 0) return c;
        }
        return remaining() - that.remaining();
    }

    public String toString() {
        return getClass().getName() + "[pos=" + position + " lim=" + limit + " cap=" + capacity + "]";
    }
}
