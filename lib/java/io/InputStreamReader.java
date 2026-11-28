package java.io;

import java.nio.charset.Charset;
import java.nio.charset.UnsupportedCharsetException;

// Decodes bytes from an InputStream. Bytes of an incomplete UTF-8 sequence at the
// end of a chunk are kept for the next read, so characters split across chunks
// decode correctly.
/**
 * A bridge from byte streams to character streams, which decodes bytes with a charset.
 */
public class InputStreamReader extends Reader {
    private final InputStream in;
    private final Charset cs;
    private final byte[] bytes = new byte[8192];
    private int pending;
    private String decoded = "";
    private int decodedPos;
    private boolean eof;

    public InputStreamReader(InputStream in) {
        this(in, Charset.defaultCharset());
    }

    public InputStreamReader(InputStream in, String charsetName) throws UnsupportedEncodingException {
        this(in, charset(charsetName));
    }

    public InputStreamReader(InputStream in, Charset cs) {
        super(in);
        this.in = in;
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

    // Number of trailing bytes that form an incomplete UTF-8 sequence.
    private static int incompleteTail(byte[] b, int total) {
        for (int i = total - 1; i >= 0 && i >= total - 3; i--) {
            int v = b[i] & 0xFF;
            if ((v & 0xC0) == 0x80) continue;
            int needed = v >= 0xF0 ? 4 : v >= 0xE0 ? 3 : v >= 0xC0 ? 2 : 1;
            return needed > total - i ? total - i : 0;
        }
        return 0;
    }

    // Makes at least one decoded character available. Returns false at end of stream.
    private boolean fill() throws IOException {
        while (decodedPos >= decoded.length()) {
            if (eof) return false;
            int n = in.read(bytes, pending, bytes.length - pending);
            if (n < 0) {
                eof = true;
                decoded = pending > 0 ? new String(bytes, 0, pending, cs) : "";
                pending = 0;
                decodedPos = 0;
                continue;
            }
            int total = pending + n;
            int keep = cs.name().equals("UTF-8") ? incompleteTail(bytes, total) : 0;
            decoded = new String(bytes, 0, total - keep, cs);
            System.arraycopy(bytes, total - keep, bytes, 0, keep);
            pending = keep;
            decodedPos = 0;
        }
        return true;
    }

    public int read(char[] cbuf, int off, int len) throws IOException {
        if (len == 0) return 0;
        if (!fill()) return -1;
        int n = Math.min(len, decoded.length() - decodedPos);
        decoded.getChars(decodedPos, decodedPos + n, cbuf, off);
        decodedPos += n;
        return n;
    }

    public boolean ready() throws IOException {
        return decodedPos < decoded.length() || in.available() > 0;
    }

    public void close() throws IOException {
        in.close();
    }
}
