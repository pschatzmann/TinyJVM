package java.nio;

final class HeapCharBuffer extends CharBuffer {
    HeapCharBuffer(char[] hb, int mark, int position, int limit, int capacity, int offset, boolean readOnly) {
        super(mark, position, limit, capacity, hb, offset, readOnly);
    }
}
