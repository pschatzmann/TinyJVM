package java.nio.channels;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.Reader;
import java.io.Writer;
import java.nio.ByteBuffer;
import java.nio.charset.Charset;

// Adapters between channels and streams (java.nio.channels.Channels).
public final class Channels {
    private Channels() {
    }

    public static InputStream newInputStream(final ReadableByteChannel ch) {
        return new InputStream() {
            public int read() throws IOException {
                byte[] one = new byte[1];
                int n = read(one, 0, 1);
                return n <= 0 ? -1 : one[0] & 0xFF;
            }

            public int read(byte[] b, int off, int len) throws IOException {
                if (len == 0) return 0;
                int n = ch.read(ByteBuffer.wrap(b, off, len));
                return n;
            }

            public void close() throws IOException {
                ch.close();
            }
        };
    }

    public static OutputStream newOutputStream(final WritableByteChannel ch) {
        return new OutputStream() {
            public void write(int b) throws IOException {
                write(new byte[] {(byte) b}, 0, 1);
            }

            public void write(byte[] b, int off, int len) throws IOException {
                ByteBuffer buf = ByteBuffer.wrap(b, off, len);
                while (buf.hasRemaining()) ch.write(buf);
            }

            public void close() throws IOException {
                ch.close();
            }
        };
    }

    public static ReadableByteChannel newChannel(final InputStream in) {
        return new ReadableByteChannel() {
            private boolean open = true;

            public int read(ByteBuffer dst) throws IOException {
                int want = dst.remaining();
                if (want == 0) return 0;
                byte[] buf = new byte[want];
                int n = in.read(buf, 0, want);
                if (n > 0) dst.put(buf, 0, n);
                return n;
            }

            public boolean isOpen() {
                return open;
            }

            public void close() throws IOException {
                open = false;
                in.close();
            }
        };
    }

    public static WritableByteChannel newChannel(final OutputStream out) {
        return new WritableByteChannel() {
            private boolean open = true;

            public int write(ByteBuffer src) throws IOException {
                int n = src.remaining();
                byte[] buf = new byte[n];
                src.get(buf);
                out.write(buf, 0, n);
                return n;
            }

            public boolean isOpen() {
                return open;
            }

            public void close() throws IOException {
                open = false;
                out.close();
            }
        };
    }

    public static Reader newReader(ReadableByteChannel ch, Charset cs) {
        return new InputStreamReader(newInputStream(ch), cs);
    }

    public static Reader newReader(ReadableByteChannel ch, String charsetName) {
        return new InputStreamReader(newInputStream(ch), Charset.forName(charsetName));
    }

    public static Writer newWriter(WritableByteChannel ch, Charset cs) {
        return new OutputStreamWriter(newOutputStream(ch), cs);
    }

    public static Writer newWriter(WritableByteChannel ch, String charsetName) {
        return new OutputStreamWriter(newOutputStream(ch), Charset.forName(charsetName));
    }
}
