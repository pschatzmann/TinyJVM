package java.io;

import java.nio.charset.Charset;
import java.nio.charset.UnsupportedCharsetException;

// Encodes characters to an OutputStream. A high surrogate at the end of one write
// is held back until its low surrogate arrives.
/**
 * A bridge from character streams to byte streams, which encodes characters with a charset.
 */
public class OutputStreamWriter extends Writer {
    private final OutputStream out;
    private final Charset cs;
    private char highSurrogate;

    public OutputStreamWriter(OutputStream out) {
        this(out, Charset.defaultCharset());
    }

    public OutputStreamWriter(OutputStream out, String charsetName) throws UnsupportedEncodingException {
        this(out, charset(charsetName));
    }

    public OutputStreamWriter(OutputStream out, Charset cs) {
        super(out);
        this.out = out;
        this.cs = cs;
    }

    private static Charset charset(String name) throws UnsupportedEncodingException {
        if (name == null) throw new NullPointerException("charsetName");
        try {
            return Charset.forName(name);
        } catch (UnsupportedCharsetException e) {
            throw new UnsupportedEncodingException(name);
        }
    }

    public String getEncoding() {
        return cs.name();
    }

    public void write(char[] buf, int offset, int count) throws IOException {
        if (count == 0) return;
        StringBuilder text = new StringBuilder(count + 1);
        if (highSurrogate != 0) {
            text.append(highSurrogate);
            highSurrogate = 0;
        }
        text.append(buf, offset, count);
        int last = text.length() - 1;
        if (Character.isHighSurrogate(text.charAt(last))) {
            highSurrogate = text.charAt(last);
            text.setLength(last);
        }
        if (text.length() > 0) out.write(text.toString().getBytes(cs));
    }

    public void write(int c) throws IOException {
        write(new char[] {(char) c}, 0, 1);
    }

    public void flush() throws IOException {
        out.flush();
    }

    public void close() throws IOException {
        flush();
        out.close();
    }
}
