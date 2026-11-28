package java.nio;

// A long buffer over an array: the JDK 8 signatures of java.nio.LongBuffer.
public abstract class LongBuffer extends Buffer implements Comparable<LongBuffer> {
    final long[] hb;
    final int offset;
    final boolean readOnly;

    LongBuffer(int mark, int position, int limit, int capacity, long[] hb, int offset, boolean readOnly) {
        super(mark, position, limit, capacity);
        this.hb = hb;
        this.offset = offset;
        this.readOnly = readOnly;
    }

    public static LongBuffer allocate(int capacity) {
        if (capacity < 0) throw new IllegalArgumentException("capacity < 0: " + capacity);
        return new HeapLongBuffer(new long[capacity], -1, 0, capacity, capacity, 0, false);
    }

    public static LongBuffer wrap(long[] array, int offset, int length) {
        if (offset < 0 || length < 0 || offset > array.length - length) throw new IndexOutOfBoundsException();
        return new HeapLongBuffer(array, -1, offset, offset + length, array.length, 0, false);
    }

    public static LongBuffer wrap(long[] array) {
        return wrap(array, 0, array.length);
    }

    public long get() {
        return hb[offset + nextGetIndex(1)];
    }

    public long get(int index) {
        checkIndex(index, 1);
        return hb[offset + index];
    }

    public LongBuffer get(long[] dst, int off, int length) {
        checkBounds(off, length, dst.length);
        if (length > remaining()) throw new BufferUnderflowException();
        for (int i = 0; i < length; i++) dst[off + i] = get();
        return this;
    }

    public LongBuffer get(long[] dst) {
        return get(dst, 0, dst.length);
    }

    private void checkWritable() {
        if (readOnly) throw new ReadOnlyBufferException();
    }

    public LongBuffer put(long x) {
        checkWritable();
        hb[offset + nextPutIndex(1)] = x;
        return this;
    }

    public LongBuffer put(int index, long x) {
        checkWritable();
        checkIndex(index, 1);
        hb[offset + index] = x;
        return this;
    }

    public LongBuffer put(long[] src, int off, int length) {
        checkWritable();
        checkBounds(off, length, src.length);
        if (length > remaining()) throw new BufferOverflowException();
        for (int i = 0; i < length; i++) put(src[off + i]);
        return this;
    }

    public final LongBuffer put(long[] src) {
        return put(src, 0, src.length);
    }

    public LongBuffer put(LongBuffer src) {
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

    public final long[] array() {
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

    public LongBuffer slice() {
        int rem = remaining();
        return new HeapLongBuffer(hb, -1, 0, rem, rem, offset + position, readOnly);
    }

    public LongBuffer duplicate() {
        return new HeapLongBuffer(hb, mark, position, limit, capacity, offset, readOnly);
    }

    public LongBuffer asReadOnlyBuffer() {
        return new HeapLongBuffer(hb, mark, position, limit, capacity, offset, true);
    }

    public LongBuffer compact() {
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
        if (!(ob instanceof LongBuffer)) return false;
        LongBuffer that = (LongBuffer) ob;
        int size = remaining();
        if (size != that.remaining()) return false;
        for (int i = 0; i < size; i++) {
            long a = get(position + i), b = that.get(that.position + i);
            if (!(a == b)) return false;
        }
        return true;
    }

    public int compareTo(LongBuffer that) {
        int n = Math.min(remaining(), that.remaining());
        for (int i = 0; i < n; i++) {
            long a = get(position + i), b = that.get(that.position + i);
            int c = Long.compare(a, b);
            if (c != 0) return c;
        }
        return remaining() - that.remaining();
    }

    public String toString() {
        return getClass().getName() + "[pos=" + position + " lim=" + limit + " cap=" + capacity + "]";
    }
}
