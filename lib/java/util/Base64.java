package java.util;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;

// Base64 encoders and decoders (java.util.Base64): the basic, URL-safe and MIME (RFC 2045) variants.
/**
 * Encoders and decoders for Base64, the basic, URL-safe and MIME variants.
 */
public class Base64 {
    private static final char[] BASIC = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/".toCharArray();
    private static final char[] URL = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_".toCharArray();

    private Base64() {
    }

    public static Encoder getEncoder() {
        return new Encoder(BASIC, true, 0, null);
    }

    public static Encoder getUrlEncoder() {
        return new Encoder(URL, true, 0, null);
    }

    // Lines of at most 76 characters, separated by CRLF.
    public static Encoder getMimeEncoder() {
        return new Encoder(BASIC, true, 76, "\r\n");
    }

    public static Decoder getDecoder() {
        return new Decoder(false, false);
    }

    public static Decoder getUrlDecoder() {
        return new Decoder(true, false);
    }

    // Skips the characters outside the alphabet (line breaks, for example).
    public static Decoder getMimeDecoder() {
        return new Decoder(false, true);
    }

    public static class Encoder {
        private final char[] alphabet;
        private final boolean padding;
        private final int lineMax;
        private final String separator;

        Encoder(char[] alphabet, boolean padding, int lineMax, String separator) {
            this.alphabet = alphabet;
            this.padding = padding;
            this.lineMax = lineMax;
            this.separator = separator;
        }

        public Encoder withoutPadding() {
            return new Encoder(alphabet, false, lineMax, separator);
        }

        public byte[] encode(byte[] src) {
            return encodeToString(src).getBytes(StandardCharsets.ISO_8859_1);
        }

        public String encodeToString(byte[] src) {
            StringBuilder sb = new StringBuilder();
            int i = 0;
            while (i + 2 < src.length) {
                int v = ((src[i] & 0xFF) << 16) | ((src[i + 1] & 0xFF) << 8) | (src[i + 2] & 0xFF);
                sb.append(alphabet[(v >> 18) & 63]).append(alphabet[(v >> 12) & 63])
                        .append(alphabet[(v >> 6) & 63]).append(alphabet[v & 63]);
                i += 3;
            }
            int rest = src.length - i;
            if (rest == 1) {
                int v = (src[i] & 0xFF) << 16;
                sb.append(alphabet[(v >> 18) & 63]).append(alphabet[(v >> 12) & 63]);
                if (padding) sb.append("==");
            } else if (rest == 2) {
                int v = ((src[i] & 0xFF) << 16) | ((src[i + 1] & 0xFF) << 8);
                sb.append(alphabet[(v >> 18) & 63]).append(alphabet[(v >> 12) & 63]).append(alphabet[(v >> 6) & 63]);
                if (padding) sb.append('=');
            }
            if (lineMax <= 0) return sb.toString();
            // The separator goes between the lines, never at the start or the end.
            StringBuilder lines = new StringBuilder();
            for (int k = 0; k < sb.length(); k += lineMax) {
                if (k > 0) lines.append(separator);
                lines.append(sb, k, Math.min(k + lineMax, sb.length()));
            }
            return lines.toString();
        }

        public ByteBuffer encode(ByteBuffer buffer) {
            byte[] bytes = new byte[buffer.remaining()];
            buffer.get(bytes);
            return ByteBuffer.wrap(encode(bytes));
        }
    }

    public static class Decoder {
        private final boolean url;
        private final boolean mime;

        Decoder(boolean url, boolean mime) {
            this.url = url;
            this.mime = mime;
        }

        public byte[] decode(byte[] src) {
            return decode(new String(src, StandardCharsets.ISO_8859_1));
        }

        public byte[] decode(String src) {
            java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
            int acc = 0;
            int bits = 0;
            for (int i = 0; i < src.length(); i++) {
                char c = src.charAt(i);
                int v;
                if (c >= 'A' && c <= 'Z') v = c - 'A';
                else if (c >= 'a' && c <= 'z') v = c - 'a' + 26;
                else if (c >= '0' && c <= '9') v = c - '0' + 52;
                else if (c == (url ? '-' : '+')) v = 62;
                else if (c == (url ? '_' : '/')) v = 63;
                else if (c == '=') break;
                else if (mime) continue;
                else throw new IllegalArgumentException("Illegal base64 character " + Integer.toHexString(c));
                acc = (acc << 6) | v;
                bits += 6;
                if (bits >= 8) {
                    bits -= 8;
                    out.write((acc >> bits) & 0xFF);
                }
            }
            return out.toByteArray();
        }
    }
}
