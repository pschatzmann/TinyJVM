package java.nio;

final class HeapIntBuffer extends IntBuffer {
    HeapIntBuffer(int[] hb, int mark, int position, int limit, int capacity, int offset, boolean readOnly) {
        super(mark, position, limit, capacity, hb, offset, readOnly);
    }
}
