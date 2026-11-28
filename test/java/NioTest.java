import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.CharBuffer;
import java.nio.DoubleBuffer;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.nio.LongBuffer;
import java.nio.ShortBuffer;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;

// java.nio buffers: positions and limits, byte order, views and the exceptions.
public class NioTest {
    public static void main(String[] args) throws Exception {
        ByteBuffer bb = ByteBuffer.allocate(16);
        System.out.println(bb);
        bb.putInt(0x01020304).putShort((short) -2).put((byte) 7);
        System.out.println(bb.position() + " " + bb.remaining() + " " + bb.get(0) + " " + bb.get(3));
        bb.flip();
        System.out.println(bb);
        System.out.println(bb.getInt() + " " + bb.getShort() + " " + bb.get() + " " + bb.hasRemaining());

        ByteBuffer le = ByteBuffer.allocate(8).order(ByteOrder.LITTLE_ENDIAN);
        le.putInt(0, 0x0A0B0C0D);
        System.out.println(le.order() + " " + le.get(0) + " " + le.get(3) + " " + le.getInt(0));
        le.putLong(0L);
        le.putLong(0, 1234567890123L);
        System.out.println(le.getLong(0) + " " + ByteOrder.nativeOrder());

        ByteBuffer wrapped = ByteBuffer.wrap(new byte[] {1, 2, 3, 4, 5, 6});
        wrapped.position(2);
        ByteBuffer slice = wrapped.slice();
        System.out.println(slice + " " + slice.get(0) + " " + slice.arrayOffset());
        ByteBuffer dup = wrapped.duplicate();
        dup.position(4);
        System.out.println(wrapped.position() + " " + dup.position() + " " + wrapped.equals(dup));
        wrapped.position(0);
        ByteBuffer copy = ByteBuffer.wrap(new byte[] {1, 2, 3, 4, 5, 6});
        System.out.println(wrapped.equals(copy) + " " + (wrapped.hashCode() == copy.hashCode()));
        System.out.println(ByteBuffer.wrap(new byte[] {1, 2}).compareTo(ByteBuffer.wrap(new byte[] {1, 3})));

        ByteBuffer compactMe = ByteBuffer.allocate(6);
        compactMe.put(new byte[] {10, 20, 30, 40});
        compactMe.flip();
        compactMe.get();
        compactMe.compact();
        System.out.println(compactMe + " " + compactMe.get(0) + " " + compactMe.get(1));

        ByteBuffer ro = ByteBuffer.allocate(4).asReadOnlyBuffer();
        try {
            ro.put((byte) 1);
        } catch (java.nio.ReadOnlyBufferException e) {
            System.out.println("read-only");
        }
        System.out.println(ro.isReadOnly() + " " + ro.hasArray());

        try {
            ByteBuffer.allocate(2).getInt();
        } catch (java.nio.BufferUnderflowException e) {
            System.out.println("underflow");
        }
        try {
            ByteBuffer.allocate(2).position(3);
        } catch (IllegalArgumentException e) {
            System.out.println("bad position");
        }

        IntBuffer ints = IntBuffer.allocate(4);
        ints.put(5).put(6);
        ints.flip();
        System.out.println(ints + " " + ints.get() + " " + ints.get(1));
        LongBuffer longs = LongBuffer.wrap(new long[] {7L, 8L});
        System.out.println(longs.remaining() + " " + longs.get(1));
        ShortBuffer shorts = ShortBuffer.allocate(2);
        shorts.put((short) 300);
        System.out.println(shorts.position() + " " + shorts.array()[0]);
        FloatBuffer floats = FloatBuffer.wrap(new float[] {1.5f, -2.25f});
        System.out.println(floats.get(1) + " " + floats.compareTo(FloatBuffer.wrap(new float[] {1.5f, 0f})));
        DoubleBuffer doubles = DoubleBuffer.allocate(1);
        doubles.put(2.5);
        System.out.println(doubles.get(0) + " " + doubles.hashCode());

        CharBuffer chars = CharBuffer.wrap("hello world");
        System.out.println(chars + " " + chars.length() + " " + chars.charAt(4) + " " + chars.subSequence(6, 11));
        CharBuffer cb = CharBuffer.allocate(8);
        cb.put("abc").append('d');
        cb.flip();
        System.out.println(cb + " " + cb.remaining());

        Charset utf8 = StandardCharsets.UTF_8;
        ByteBuffer encoded = utf8.encode("héllo");
        System.out.println(encoded.remaining());
        System.out.println(utf8.decode(encoded));
        System.out.println(StandardCharsets.ISO_8859_1.encode(CharBuffer.wrap("abc")).remaining());
    }
}
