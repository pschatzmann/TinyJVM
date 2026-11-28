package java.nio;

final class HeapByteBuffer extends ByteBuffer {
    HeapByteBuffer(byte[] hb, int mark, int position, int limit, int capacity, int offset, boolean readOnly) {
        super(mark, position, limit, capacity, hb, offset, readOnly);
    }
}
