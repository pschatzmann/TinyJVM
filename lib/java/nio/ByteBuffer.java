package java.nio;

// A byte buffer over an array: the JDK 8 signatures of java.nio.ByteBuffer.
public abstract class ByteBuffer extends Buffer implements Comparable<ByteBuffer> {
    final byte[] hb;
    final int offset;
    final boolean readOnly;

    ByteBuffer(int mark, int position, int limit, int capacity, byte[] hb, int offset, boolean readOnly) {
        super(mark, position, limit, capacity);
        this.hb = hb;
        this.offset = offset;
        this.readOnly = readOnly;
    }

    // The VM has no memory outside the heap: a direct buffer is an ordinary one (only the speed would differ).
    public static ByteBuffer allocateDirect(int capacity) {
        return allocate(capacity);
    }

    public static ByteBuffer allocate(int capacity) {
        if (capacity < 0) throw new IllegalArgumentException("capacity < 0: " + capacity);
        return new HeapByteBuffer(new byte[capacity], -1, 0, capacity, capacity, 0, false);
    }

    public static ByteBuffer wrap(byte[] array, int offset, int length) {
        if (offset < 0 || length < 0 || offset > array.length - length) throw new IndexOutOfBoundsException();
        return new HeapByteBuffer(array, -1, offset, offset + length, array.length, 0, false);
    }

    public static ByteBuffer wrap(byte[] array) {
        return wrap(array, 0, array.length);
    }

    public byte get() {
        return hb[offset + nextGetIndex(1)];
    }

    public byte get(int index) {
        checkIndex(index, 1);
        return hb[offset + index];
    }

    public ByteBuffer get(byte[] dst, int off, int length) {
        checkBounds(off, length, dst.length);
        if (length > remaining()) throw new BufferUnderflowException();
        for (int i = 0; i < length; i++) dst[off + i] = get();
        return this;
    }

    public ByteBuffer get(byte[] dst) {
        return get(dst, 0, dst.length);
    }

    private void checkWritable() {
        if (readOnly) throw new ReadOnlyBufferException();
    }

    public ByteBuffer put(byte x) {
        checkWritable();
        hb[offset + nextPutIndex(1)] = x;
        return this;
    }

    public ByteBuffer put(int index, byte x) {
        checkWritable();
        checkIndex(index, 1);
        hb[offset + index] = x;
        return this;
    }

    public ByteBuffer put(byte[] src, int off, int length) {
        checkWritable();
        checkBounds(off, length, src.length);
        if (length > remaining()) throw new BufferOverflowException();
        for (int i = 0; i < length; i++) put(src[off + i]);
        return this;
    }

    public final ByteBuffer put(byte[] src) {
        return put(src, 0, src.length);
    }

    public ByteBuffer put(ByteBuffer src) {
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

    public final byte[] array() {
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

    public ByteBuffer slice() {
        int rem = remaining();
        return new HeapByteBuffer(hb, -1, 0, rem, rem, offset + position, readOnly);
    }

    public ByteBuffer duplicate() {
        return new HeapByteBuffer(hb, mark, position, limit, capacity, offset, readOnly);
    }

    public ByteBuffer asReadOnlyBuffer() {
        return new HeapByteBuffer(hb, mark, position, limit, capacity, offset, true);
    }

    public ByteBuffer compact() {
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
        if (!(ob instanceof ByteBuffer)) return false;
        ByteBuffer that = (ByteBuffer) ob;
        int size = remaining();
        if (size != that.remaining()) return false;
        for (int i = 0; i < size; i++) {
            byte a = get(position + i), b = that.get(that.position + i);
            if (!(a == b)) return false;
        }
        return true;
    }

    public int compareTo(ByteBuffer that) {
        int n = Math.min(remaining(), that.remaining());
        for (int i = 0; i < n; i++) {
            byte a = get(position + i), b = that.get(that.position + i);
            int c = Byte.compare(a, b);
            if (c != 0) return c;
        }
        return remaining() - that.remaining();
    }

    public String toString() {
        return getClass().getName() + "[pos=" + position + " lim=" + limit + " cap=" + capacity + "]";
    }

    // Byte order of the multi-byte accessors (big-endian by default).
    private ByteOrder order = ByteOrder.BIG_ENDIAN;

    public final ByteOrder order() {
        return order;
    }

    public final ByteBuffer order(ByteOrder bo) {
        order = bo;
        return this;
    }

    // Reads or writes n bytes starting at the array index, in the byte order of the buffer.
    private long bits(int index, int n) {
        long v = 0;
        if (order == ByteOrder.BIG_ENDIAN) {
            for (int k = 0; k < n; k++) v = (v << 8) | (hb[offset + index + k] & 0xFF);
        } else {
            for (int k = n - 1; k >= 0; k--) v = (v << 8) | (hb[offset + index + k] & 0xFF);
        }
        return v;
    }

    private void setBits(int index, int n, long v) {
        if (order == ByteOrder.BIG_ENDIAN) {
            for (int k = n - 1; k >= 0; k--) {
                hb[offset + index + k] = (byte) v;
                v >>= 8;
            }
        } else {
            for (int k = 0; k < n; k++) {
                hb[offset + index + k] = (byte) v;
                v >>= 8;
            }
        }
    }

    public char getChar() { return (char) bits(nextGetIndex(2), 2); }
    public char getChar(int index) { return (char) bits(checkIndex(index, 2), 2); }
    public ByteBuffer putChar(char value) { setBits(nextPutIndex(2), 2, value); return this; }
    public ByteBuffer putChar(int index, char value) { setBits(checkWritableIndex(index, 2), 2, value); return this; }

    public short getShort() { return (short) bits(nextGetIndex(2), 2); }
    public short getShort(int index) { return (short) bits(checkIndex(index, 2), 2); }
    public ByteBuffer putShort(short value) { setBits(nextPutIndex(2), 2, value); return this; }
    public ByteBuffer putShort(int index, short value) { setBits(checkWritableIndex(index, 2), 2, value); return this; }

    public int getInt() { return (int) bits(nextGetIndex(4), 4); }
    public int getInt(int index) { return (int) bits(checkIndex(index, 4), 4); }
    public ByteBuffer putInt(int value) { setBits(nextPutIndex(4), 4, value); return this; }
    public ByteBuffer putInt(int index, int value) { setBits(checkWritableIndex(index, 4), 4, value); return this; }

    public long getLong() { return bits(nextGetIndex(8), 8); }
    public long getLong(int index) { return bits(checkIndex(index, 8), 8); }
    public ByteBuffer putLong(long value) { setBits(nextPutIndex(8), 8, value); return this; }
    public ByteBuffer putLong(int index, long value) { setBits(checkWritableIndex(index, 8), 8, value); return this; }

    public float getFloat() { return Float.intBitsToFloat((int) bits(nextGetIndex(4), 4)); }
    public float getFloat(int index) { return Float.intBitsToFloat((int) bits(checkIndex(index, 4), 4)); }
    public ByteBuffer putFloat(float value) { setBits(nextPutIndex(4), 4, Float.floatToRawIntBits(value)); return this; }
    public ByteBuffer putFloat(int index, float value) {
        setBits(checkWritableIndex(index, 4), 4, Float.floatToRawIntBits(value)); return this;
    }

    public double getDouble() { return Double.longBitsToDouble(bits(nextGetIndex(8), 8)); }
    public double getDouble(int index) { return Double.longBitsToDouble(bits(checkIndex(index, 8), 8)); }
    public ByteBuffer putDouble(double value) { setBits(nextPutIndex(8), 8, Double.doubleToRawLongBits(value)); return this; }
    public ByteBuffer putDouble(int index, double value) {
        setBits(checkWritableIndex(index, 8), 8, Double.doubleToRawLongBits(value)); return this;
    }

    private int checkWritableIndex(int index, int n) {
        if (readOnly) throw new ReadOnlyBufferException();
        return checkIndex(index, n);
    }

    // Covariant overrides (the buffer methods return the buffer itself).
    public ByteBuffer position(int newPosition) {
        super.position(newPosition);
        return this;
    }

    public ByteBuffer clear() {
        super.clear();
        return this;
    }

    public ByteBuffer flip() {
        super.flip();
        return this;
    }
}
