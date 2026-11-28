package java.nio.charset;

import java.io.UnsupportedEncodingException;
import java.nio.ByteBuffer;
import java.nio.CharBuffer;

// Minimal Charset: UTF-8, ISO-8859-1 and US-ASCII, through the String
// conversions of the VM.
public abstract class Charset implements Comparable<Charset> {
    private final String canonicalName;

    protected Charset(String canonicalName) {
        this.canonicalName = canonicalName;
    }

    public static Charset forName(String charsetName) {
        if (charsetName == null) throw new IllegalArgumentException("charsetName");
        if (charsetName.length() == 0) throw new IllegalCharsetNameException(charsetName);
        try {
            "".getBytes(charsetName);
        } catch (UnsupportedEncodingException e) {
            throw new UnsupportedCharsetException(charsetName);
        }
        return new Simple(canonicalNameOf(charsetName));
    }

    public static boolean isSupported(String charsetName) {
        try {
            forName(charsetName);
            return true;
        } catch (IllegalCharsetNameException e) {
            return false;
        } catch (UnsupportedCharsetException e) {
            return false;
        }
    }

    public String displayName() {
        return canonicalName;
    }

    public boolean canEncode() {
        return true;
    }

    public CharsetEncoder newEncoder() {
        return new CharsetEncoder(this);
    }

    public CharsetDecoder newDecoder() {
        return new CharsetDecoder(this);
    }

    public static Charset defaultCharset() {
        return new Simple("UTF-8");
    }

    private static String canonicalNameOf(String name) {
        String upper = name.toUpperCase();
        if (upper.equals("UTF8")) return "UTF-8";
        if (upper.equals("ISO8859_1") || upper.equals("LATIN1")) return "ISO-8859-1";
        if (upper.equals("ASCII")) return "US-ASCII";
        if (upper.equals("UTF16")) return "UTF-16";
        return upper;
    }

    public final String name() {
        return canonicalName;
    }

    // Decodes the remaining bytes of the buffer, which is consumed.
    public final CharBuffer decode(ByteBuffer bb) {
        byte[] bytes = new byte[bb.remaining()];
        bb.get(bytes);
        try {
            return CharBuffer.wrap(new String(bytes, canonicalName).toCharArray());
        } catch (UnsupportedEncodingException e) {
            throw new UnsupportedCharsetException(canonicalName);
        }
    }

    // Encodes the remaining characters of the buffer, which is consumed.
    public final ByteBuffer encode(CharBuffer cb) {
        String text = cb.toString();
        cb.position(cb.limit());
        return encode(text);
    }

    public final ByteBuffer encode(String str) {
        try {
            return ByteBuffer.wrap(str.getBytes(canonicalName));
        } catch (UnsupportedEncodingException e) {
            throw new UnsupportedCharsetException(canonicalName);
        }
    }

    public final int compareTo(Charset other) {
        return name().compareTo(other.name());
    }

    public final String toString() {
        return name();
    }

    private static final class Simple extends Charset {
        Simple(String name) {
            super(name);
        }
    }
}
