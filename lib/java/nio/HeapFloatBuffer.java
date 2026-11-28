package java.nio;

final class HeapFloatBuffer extends FloatBuffer {
    HeapFloatBuffer(float[] hb, int mark, int position, int limit, int capacity, int offset, boolean readOnly) {
        super(mark, position, limit, capacity, hb, offset, readOnly);
    }
}
