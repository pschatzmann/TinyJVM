package java.nio;

// A container of elements with a position, a limit and a capacity: the base of the
// typed buffers (java.nio.Buffer, JDK 8 signatures).
public abstract class Buffer {
    int mark = -1;
    int position;
    int limit;
    final int capacity;

    Buffer(int mark, int position, int limit, int capacity) {
        if (capacity < 0) throw new IllegalArgumentException("capacity < 0: " + capacity);
        this.capacity = capacity;
        this.limit = limit;
        this.position = position;
        this.mark = mark;
    }

    public final int capacity() {
        return capacity;
    }

    public final int position() {
        return position;
    }

    public Buffer position(int newPosition) {
        if (newPosition > limit || newPosition < 0) {
            throw new IllegalArgumentException("position out of range: " + newPosition);
        }
        if (mark > newPosition) mark = -1;
        position = newPosition;
        return this;
    }

    public final int limit() {
        return limit;
    }

    public Buffer limit(int newLimit) {
        if (newLimit > capacity || newLimit < 0) {
            throw new IllegalArgumentException("limit out of range: " + newLimit);
        }
        limit = newLimit;
        if (position > newLimit) position = newLimit;
        if (mark > newLimit) mark = -1;
        return this;
    }

    public Buffer mark() {
        mark = position;
        return this;
    }

    public Buffer reset() {
        if (mark < 0) throw new InvalidMarkException();
        position = mark;
        return this;
    }

    public Buffer clear() {
        position = 0;
        limit = capacity;
        mark = -1;
        return this;
    }

    public Buffer flip() {
        limit = position;
        position = 0;
        mark = -1;
        return this;
    }

    public Buffer rewind() {
        position = 0;
        mark = -1;
        return this;
    }

    public final int remaining() {
        int rem = limit - position;
        return rem > 0 ? rem : 0;
    }

    public final boolean hasRemaining() {
        return position < limit;
    }

    public abstract boolean isReadOnly();

    public abstract boolean hasArray();

    public abstract Object array();

    public abstract int arrayOffset();

    public abstract boolean isDirect();

    // Helpers for the typed buffers.

    final int nextGetIndex(int nb) {
        if (limit - position < nb) throw new BufferUnderflowException();
        int p = position;
        position += nb;
        return p;
    }

    final int nextPutIndex(int nb) {
        if (limit - position < nb) throw new BufferOverflowException();
        int p = position;
        position += nb;
        return p;
    }

    final int checkIndex(int i, int nb) {
        if (i < 0 || nb > limit - i) throw new IndexOutOfBoundsException("index " + i);
        return i;
    }

    final void checkBounds(int off, int len, int size) {
        if ((off | len) < 0 || len > size - off) throw new IndexOutOfBoundsException();
    }
}
