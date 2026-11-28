package java.nio;

// A double buffer over an array: the JDK 8 signatures of java.nio.DoubleBuffer.
public abstract class DoubleBuffer extends Buffer implements Comparable<DoubleBuffer> {
    final double[] hb;
    final int offset;
    final boolean readOnly;

    DoubleBuffer(int mark, int position, int limit, int capacity, double[] hb, int offset, boolean readOnly) {
        super(mark, position, limit, capacity);
        this.hb = hb;
        this.offset = offset;
        this.readOnly = readOnly;
    }

    public static DoubleBuffer allocate(int capacity) {
        if (capacity < 0) throw new IllegalArgumentException("capacity < 0: " + capacity);
        return new HeapDoubleBuffer(new double[capacity], -1, 0, capacity, capacity, 0, false);
    }

    public static DoubleBuffer wrap(double[] array, int offset, int length) {
        if (offset < 0 || length < 0 || offset > array.length - length) throw new IndexOutOfBoundsException();
        return new HeapDoubleBuffer(array, -1, offset, offset + length, array.length, 0, false);
    }

    public static DoubleBuffer wrap(double[] array) {
        return wrap(array, 0, array.length);
    }

    public double get() {
        return hb[offset + nextGetIndex(1)];
    }

    public double get(int index) {
        checkIndex(index, 1);
        return hb[offset + index];
    }

    public DoubleBuffer get(double[] dst, int off, int length) {
        checkBounds(off, length, dst.length);
        if (length > remaining()) throw new BufferUnderflowException();
        for (int i = 0; i < length; i++) dst[off + i] = get();
        return this;
    }

    public DoubleBuffer get(double[] dst) {
        return get(dst, 0, dst.length);
    }

    private void checkWritable() {
        if (readOnly) throw new ReadOnlyBufferException();
    }

    public DoubleBuffer put(double x) {
        checkWritable();
        hb[offset + nextPutIndex(1)] = x;
        return this;
    }

    public DoubleBuffer put(int index, double x) {
        checkWritable();
        checkIndex(index, 1);
        hb[offset + index] = x;
        return this;
    }

    public DoubleBuffer put(double[] src, int off, int length) {
        checkWritable();
        checkBounds(off, length, src.length);
        if (length > remaining()) throw new BufferOverflowException();
        for (int i = 0; i < length; i++) put(src[off + i]);
        return this;
    }

    public final DoubleBuffer put(double[] src) {
        return put(src, 0, src.length);
    }

    public DoubleBuffer put(DoubleBuffer src) {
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

    public final double[] array() {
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

    public DoubleBuffer slice() {
        int rem = remaining();
        return new HeapDoubleBuffer(hb, -1, 0, rem, rem, offset + position, readOnly);
    }

    public DoubleBuffer duplicate() {
        return new HeapDoubleBuffer(hb, mark, position, limit, capacity, offset, readOnly);
    }

    public DoubleBuffer asReadOnlyBuffer() {
        return new HeapDoubleBuffer(hb, mark, position, limit, capacity, offset, true);
    }

    public DoubleBuffer compact() {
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
        if (!(ob instanceof DoubleBuffer)) return false;
        DoubleBuffer that = (DoubleBuffer) ob;
        int size = remaining();
        if (size != that.remaining()) return false;
        for (int i = 0; i < size; i++) {
            double a = get(position + i), b = that.get(that.position + i);
            if (!((a == b || (a != a && b != b)))) return false;
        }
        return true;
    }

    public int compareTo(DoubleBuffer that) {
        int n = Math.min(remaining(), that.remaining());
        for (int i = 0; i < n; i++) {
            double a = get(position + i), b = that.get(that.position + i);
            int c = Double.compare(a, b);
            if (c != 0) return c;
        }
        return remaining() - that.remaining();
    }

    public String toString() {
        return getClass().getName() + "[pos=" + position + " lim=" + limit + " cap=" + capacity + "]";
    }
}
