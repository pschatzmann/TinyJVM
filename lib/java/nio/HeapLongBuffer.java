package java.nio;

final class HeapLongBuffer extends LongBuffer {
    HeapLongBuffer(long[] hb, int mark, int position, int limit, int capacity, int offset, boolean readOnly) {
        super(mark, position, limit, capacity, hb, offset, readOnly);
    }
}
