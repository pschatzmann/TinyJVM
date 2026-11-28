package java.nio.charset;

import java.io.UnsupportedEncodingException;
import java.nio.ByteBuffer;
import java.nio.CharBuffer;

// Encodes characters into bytes, a buffer at a time (java.nio.charset.CharsetEncoder), and tells whether
// characters can be represented in a charset. A high surrogate at the end of the input waits for the next
// call. Unmappable characters are replaced by String's replacement byte (the actions are recorded, and REPORT
// is not enforced).
public class CharsetEncoder {
    private final Charset charset;
    private CodingErrorAction malformedAction = CodingErrorAction.REPORT;
    private CodingErrorAction unmappableAction = CodingErrorAction.REPORT;

    CharsetEncoder(Charset charset) {
        this.charset = charset;
    }

    public final Charset charset() {
        return charset;
    }

    public CodingErrorAction malformedInputAction() {
        return malformedAction;
    }

    public final CharsetEncoder onMalformedInput(CodingErrorAction action) {
        malformedAction = action;
        return this;
    }

    public CodingErrorAction unmappableCharacterAction() {
        return unmappableAction;
    }

    public final CharsetEncoder onUnmappableCharacter(CodingErrorAction action) {
        unmappableAction = action;
        return this;
    }

    public final CharsetEncoder reset() {
        return this;
    }

    public final CoderResult flush(ByteBuffer out) {
        return CoderResult.UNDERFLOW;
    }

    public final CoderResult encode(CharBuffer in, ByteBuffer out, boolean endOfInput) {
        int avail = in.remaining();
        if (avail == 0) return CoderResult.UNDERFLOW;
        int start = in.position();
        int count = avail;
        if (!endOfInput && Character.isHighSurrogate(in.get(start + avail - 1))) count = avail - 1;
        if (count == 0) return CoderResult.UNDERFLOW;  // a lone high surrogate: its pair has not arrived
        char[] chars = new char[count];
        for (int i = 0; i < count; i++) chars[i] = in.get(start + i);
        byte[] bytes;
        try {
            bytes = new String(chars).getBytes(charset.name());
        } catch (UnsupportedEncodingException e) {
            throw new UnsupportedCharsetException(charset.name());
        }
        if (bytes.length > out.remaining()) return CoderResult.OVERFLOW;
        out.put(bytes);
        in.position(start + count);
        return CoderResult.UNDERFLOW;
    }

    public boolean canEncode(char c) {
        String name = charset.name();
        if (name.equals("US-ASCII")) return c < 0x80;
        if (name.equals("ISO-8859-1")) return c < 0x100;
        // Unpaired surrogates cannot be encoded in UTF-8/UTF-16.
        return !Character.isSurrogate(c);
    }

    public boolean canEncode(CharSequence cs) {
        for (int i = 0; i < cs.length(); i++) {
            char c = cs.charAt(i);
            if (Character.isHighSurrogate(c) && i + 1 < cs.length()
                    && Character.isLowSurrogate(cs.charAt(i + 1))) {
                if (charset.name().equals("US-ASCII") || charset.name().equals("ISO-8859-1")) return false;
                i++;
            } else if (!canEncode(c)) {
                return false;
            }
        }
        return true;
    }

    public float averageBytesPerChar() {
        return 1.0f;
    }

    public float maxBytesPerChar() {
        return 4.0f;
    }
}
