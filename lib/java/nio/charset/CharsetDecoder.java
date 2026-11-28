package java.nio.charset;

import java.io.UnsupportedEncodingException;
import java.nio.ByteBuffer;
import java.nio.CharBuffer;

// Decodes bytes into characters, a buffer at a time (java.nio.charset.CharsetDecoder). The bytes that form
// complete characters are decoded in one step; an incomplete sequence at the end of the input waits for the
// next call. Malformed UTF-8 follows the malformed-input action (REPORT, IGNORE or REPLACE); other charsets are
// decoded by String, which replaces malformed input (the unmappable action is recorded only).
public class CharsetDecoder {
    private final Charset charset;
    private CodingErrorAction malformedAction = CodingErrorAction.REPORT;
    private CodingErrorAction unmappableAction = CodingErrorAction.REPORT;
    private String replacement = "\uFFFD";

    CharsetDecoder(Charset charset) {
        this.charset = charset;
    }

    public final Charset charset() {
        return charset;
    }

    public final String replacement() {
        return replacement;
    }

    public final CharsetDecoder replaceWith(String newReplacement) {
        replacement = newReplacement;
        return this;
    }

    public CodingErrorAction malformedInputAction() {
        return malformedAction;
    }

    public final CharsetDecoder onMalformedInput(CodingErrorAction action) {
        malformedAction = action;
        return this;
    }

    public CodingErrorAction unmappableCharacterAction() {
        return unmappableAction;
    }

    public final CharsetDecoder onUnmappableCharacter(CodingErrorAction action) {
        unmappableAction = action;
        return this;
    }

    public final CharsetDecoder reset() {
        return this;
    }

    public final CoderResult flush(CharBuffer out) {
        return CoderResult.UNDERFLOW;
    }

    public final CoderResult decode(ByteBuffer in, CharBuffer out, boolean endOfInput) {
        int avail = in.remaining();
        if (avail == 0) return CoderResult.UNDERFLOW;
        int start = in.position();
        int count = completeLength(in, start, avail, endOfInput);
        if (count == 0) return CoderResult.UNDERFLOW;  // an incomplete character: more input is needed
        if (charset.name().equals("UTF-8")) return decodeUtf8(in, out, start, count);
        byte[] bytes = new byte[count];
        for (int i = 0; i < count; i++) bytes[i] = in.get(start + i);
        char[] chars;
        try {
            chars = new String(bytes, charset.name()).toCharArray();
        } catch (UnsupportedEncodingException e) {
            throw new UnsupportedCharsetException(charset.name());
        }
        if (chars.length > out.remaining()) return CoderResult.OVERFLOW;
        out.put(chars);
        in.position(start + count);
        return CoderResult.UNDERFLOW;
    }

    // UTF-8 with the malformed-input action: each sequence is checked. A malformed sequence is reported (REPORT:
    // the characters before it are delivered and the bytes stay in the buffer), skipped (IGNORE), or replaced.
    private CoderResult decodeUtf8(ByteBuffer in, CharBuffer out, int start, int count) {
        StringBuilder text = new StringBuilder();
        int i = 0;
        while (i < count) {
            int len = utf8Length(in, start + i, count - i);
            if (len > 0) {
                text.appendCodePoint(utf8CodePoint(in, start + i, len));
                i += len;
                continue;
            }
            int bad = -len;
            if (malformedAction == CodingErrorAction.REPORT) {
                if (text.length() > out.remaining()) return CoderResult.OVERFLOW;
                out.put(text.toString());
                in.position(start + i);
                return CoderResult.malformedForLength(bad);
            }
            if (malformedAction == CodingErrorAction.REPLACE) text.append(replacement);
            i += bad;
        }
        if (text.length() > out.remaining()) return CoderResult.OVERFLOW;
        out.put(text.toString());
        in.position(start + count);
        return CoderResult.UNDERFLOW;
    }

    // The length of the valid UTF-8 sequence at pos (1 to 4), or the negated number of bytes of the malformed one.
    private static int utf8Length(ByteBuffer in, int pos, int remaining) {
        int b0 = in.get(pos) & 0xFF;
        if (b0 < 0x80) return 1;
        int need;
        int lo = 0x80;
        int hi = 0xBF;
        if (b0 >= 0xC2 && b0 <= 0xDF) {
            need = 1;
        } else if (b0 >= 0xE0 && b0 <= 0xEF) {
            need = 2;
            if (b0 == 0xE0) lo = 0xA0;
            if (b0 == 0xED) hi = 0x9F;
        } else if (b0 >= 0xF0 && b0 <= 0xF4) {
            need = 3;
            if (b0 == 0xF0) lo = 0x90;
            if (b0 == 0xF4) hi = 0x8F;
        } else {
            return -1;
        }
        for (int k = 1; k <= need; k++) {
            if (k >= remaining) return -k;
            int b = in.get(pos + k) & 0xFF;
            int l = k == 1 ? lo : 0x80;
            int h = k == 1 ? hi : 0xBF;
            if (b < l || b > h) return -k;
        }
        return need + 1;
    }

    private static int utf8CodePoint(ByteBuffer in, int pos, int len) {
        int b0 = in.get(pos) & 0xFF;
        if (len == 1) return b0;
        if (len == 2) return ((b0 & 0x1F) << 6) | (in.get(pos + 1) & 0x3F);
        if (len == 3) return ((b0 & 0x0F) << 12) | ((in.get(pos + 1) & 0x3F) << 6) | (in.get(pos + 2) & 0x3F);
        return ((b0 & 0x07) << 18) | ((in.get(pos + 1) & 0x3F) << 12) | ((in.get(pos + 2) & 0x3F) << 6)
                | (in.get(pos + 3) & 0x3F);
    }

    // The number of bytes that can be decoded now: all of them, except an incomplete character at the end.
    private int completeLength(ByteBuffer in, int start, int avail, boolean endOfInput) {
        if (endOfInput) return avail;
        String name = charset.name();
        if (name.equals("UTF-8")) {
            // Look back for the lead byte of the last character: a sequence that is still short waits.
            for (int back = 1; back <= 4 && back <= avail; back++) {
                int b = in.get(start + avail - back) & 0xFF;
                if ((b & 0xC0) == 0x80) continue;  // a continuation byte: keep looking for the lead
                int needed = b < 0x80 ? 1 : (b & 0xE0) == 0xC0 ? 2 : (b & 0xF0) == 0xE0 ? 3 : (b & 0xF8) == 0xF0 ? 4 : 1;
                return back < needed ? avail - back : avail;
            }
            return avail;
        }
        if (name.equals("UTF-16") || name.equals("UTF-16LE") || name.equals("UTF-16BE")) {
            return avail & ~1;
        }
        return avail;
    }
}
