package java.nio;

final class HeapDoubleBuffer extends DoubleBuffer {
    HeapDoubleBuffer(double[] hb, int mark, int position, int limit, int capacity, int offset, boolean readOnly) {
        super(mark, position, limit, capacity, hb, offset, readOnly);
    }
}
