package java.nio;

final class HeapShortBuffer extends ShortBuffer {
    HeapShortBuffer(short[] hb, int mark, int position, int limit, int capacity, int offset, boolean readOnly) {
        super(mark, position, limit, capacity, hb, offset, readOnly);
    }
}
