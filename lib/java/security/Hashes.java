package java.security;

import java.math.BigInteger;

// The message digests of MessageDigest: MD5, SHA-1, SHA-256 and SHA-512, computed over the whole message. The
// round constants are the roots of the first primes, computed exactly (the standard's definition) with BigInteger.
/**
 * Internal computation of message digests and the block and digest sizes of hash algorithms.
 */
public final class Hashes {
    // Used by MessageDigest and javax.crypto.Mac (not part of the JDK API).
    private Hashes() {
    }

    public static byte[] digest(String algorithm, byte[] message) throws NoSuchAlgorithmException {
        if (algorithm.equals("MD5")) return md5(message);
        if (algorithm.equals("SHA-1")) return sha1(message);
        if (algorithm.equals("SHA-256")) return sha256(message);
        if (algorithm.equals("SHA-512")) return sha512(message);
        throw new NoSuchAlgorithmException(algorithm + " MessageDigest not available");
    }

    public static int blockSize(String algorithm) {
        return algorithm.equals("SHA-512") ? 128 : 64;
    }

    public static int digestLength(String algorithm) {
        if (algorithm.equals("MD5")) return 16;
        if (algorithm.equals("SHA-1")) return 20;
        if (algorithm.equals("SHA-256")) return 32;
        return 64;
    }

    // The first n primes.
    private static int[] primes(int n) {
        int[] out = new int[n];
        int count = 0;
        for (int candidate = 2; count < n; candidate++) {
            boolean prime = true;
            for (int d = 2; d * d <= candidate; d++) {
                if (candidate % d == 0) {
                    prime = false;
                    break;
                }
            }
            if (prime) out[count++] = candidate;
        }
        return out;
    }

    // The integer k-th root of x (rounded down).
    private static BigInteger root(BigInteger x, int k) {
        BigInteger r = BigInteger.ONE.shiftLeft(x.bitLength() / k + 1);
        BigInteger kk = BigInteger.valueOf(k);
        while (true) {
            BigInteger y = r.multiply(BigInteger.valueOf(k - 1)).add(x.divide(r.pow(k - 1))).divide(kk);
            if (y.compareTo(r) >= 0) return r;
            r = y;
        }
    }

    private static final int[] K256 = new int[64];
    private static final int[] H256 = new int[8];
    private static final long[] K512 = new long[80];
    private static final long[] H512 = new long[8];
    static {
        int[] p = primes(80);
        for (int i = 0; i < 64; i++) {
            K256[i] = root(BigInteger.valueOf(p[i]).shiftLeft(96), 3).intValue();
        }
        for (int i = 0; i < 8; i++) {
            H256[i] = root(BigInteger.valueOf(p[i]).shiftLeft(64), 2).intValue();
        }
        for (int i = 0; i < 80; i++) {
            K512[i] = root(BigInteger.valueOf(p[i]).shiftLeft(192), 3).longValue();
        }
        for (int i = 0; i < 8; i++) {
            H512[i] = root(BigInteger.valueOf(p[i]).shiftLeft(128), 2).longValue();
        }
    }

    // The message with its padding: 0x80, zeros, and the length in bits (in the block's last bytes).
    private static byte[] pad(byte[] message, int block, int lengthBytes, boolean littleEndian) {
        long bits = (long) message.length * 8;
        int total = message.length + 1 + lengthBytes;
        int padded = ((total + block - 1) / block) * block;
        byte[] out = new byte[padded];
        System.arraycopy(message, 0, out, 0, message.length);
        out[message.length] = (byte) 0x80;
        for (int i = 0; i < 8; i++) {
            if (littleEndian) {
                out[padded - lengthBytes + i] = (byte) (bits >>> (8 * i));
            } else {
                out[padded - 1 - i] = (byte) (bits >>> (8 * i));
            }
        }
        return out;
    }

    private static int be(byte[] b, int off) {
        return ((b[off] & 0xFF) << 24) | ((b[off + 1] & 0xFF) << 16) | ((b[off + 2] & 0xFF) << 8) | (b[off + 3] & 0xFF);
    }

    private static int le(byte[] b, int off) {
        return (b[off] & 0xFF) | ((b[off + 1] & 0xFF) << 8) | ((b[off + 2] & 0xFF) << 16) | ((b[off + 3] & 0xFF) << 24);
    }

    private static long beLong(byte[] b, int off) {
        return ((long) be(b, off) << 32) | (be(b, off + 4) & 0xFFFFFFFFL);
    }

    private static void putBe(byte[] out, int off, int v) {
        out[off] = (byte) (v >>> 24);
        out[off + 1] = (byte) (v >>> 16);
        out[off + 2] = (byte) (v >>> 8);
        out[off + 3] = (byte) v;
    }

    private static void putLe(byte[] out, int off, int v) {
        out[off] = (byte) v;
        out[off + 1] = (byte) (v >>> 8);
        out[off + 2] = (byte) (v >>> 16);
        out[off + 3] = (byte) (v >>> 24);
    }

    private static void putBeLong(byte[] out, int off, long v) {
        putBe(out, off, (int) (v >>> 32));
        putBe(out, off + 4, (int) v);
    }

    private static int rotr(int x, int n) {
        return (x >>> n) | (x << (32 - n));
    }

    private static long rotr(long x, int n) {
        return (x >>> n) | (x << (64 - n));
    }

    private static final int[] MD5_S = {
        7, 12, 17, 22, 7, 12, 17, 22, 7, 12, 17, 22, 7, 12, 17, 22,
        5, 9, 14, 20, 5, 9, 14, 20, 5, 9, 14, 20, 5, 9, 14, 20,
        4, 11, 16, 23, 4, 11, 16, 23, 4, 11, 16, 23, 4, 11, 16, 23,
        6, 10, 15, 21, 6, 10, 15, 21, 6, 10, 15, 21, 6, 10, 15, 21 };
    private static final int[] MD5_K = {
        0xd76aa478, 0xe8c7b756, 0x242070db, 0xc1bdceee, 0xf57c0faf, 0x4787c62a, 0xa8304613, 0xfd469501,
        0x698098d8, 0x8b44f7af, 0xffff5bb1, 0x895cd7be, 0x6b901122, 0xfd987193, 0xa679438e, 0x49b40821,
        0xf61e2562, 0xc040b340, 0x265e5a51, 0xe9b6c7aa, 0xd62f105d, 0x02441453, 0xd8a1e681, 0xe7d3fbc8,
        0x21e1cde6, 0xc33707d6, 0xf4d50d87, 0x455a14ed, 0xa9e3e905, 0xfcefa3f8, 0x676f02d9, 0x8d2a4c8a,
        0xfffa3942, 0x8771f681, 0x6d9d6122, 0xfde5380c, 0xa4beea44, 0x4bdecfa9, 0xf6bb4b60, 0xbebfbc70,
        0x289b7ec6, 0xeaa127fa, 0xd4ef3085, 0x04881d05, 0xd9d4d039, 0xe6db99e5, 0x1fa27cf8, 0xc4ac5665,
        0xf4292244, 0x432aff97, 0xab9423a7, 0xfc93a039, 0x655b59c3, 0x8f0ccc92, 0xffeff47d, 0x85845dd1,
        0x6fa87e4f, 0xfe2ce6e0, 0xa3014314, 0x4e0811a1, 0xf7537e82, 0xbd3af235, 0x2ad7d2bb, 0xeb86d391 };

    static byte[] md5(byte[] message) {
        byte[] p = pad(message, 64, 8, true);
        int a0 = 0x67452301, b0 = 0xefcdab89, c0 = 0x98badcfe, d0 = 0x10325476;
        int[] m = new int[16];
        for (int blk = 0; blk < p.length; blk += 64) {
            for (int j = 0; j < 16; j++) m[j] = le(p, blk + 4 * j);
            int a = a0, b = b0, c = c0, d = d0;
            for (int i = 0; i < 64; i++) {
                int f;
                int g;
                if (i < 16) {
                    f = (b & c) | (~b & d);
                    g = i;
                } else if (i < 32) {
                    f = (d & b) | (~d & c);
                    g = (5 * i + 1) % 16;
                } else if (i < 48) {
                    f = b ^ c ^ d;
                    g = (3 * i + 5) % 16;
                } else {
                    f = c ^ (b | ~d);
                    g = (7 * i) % 16;
                }
                f = f + a + MD5_K[i] + m[g];
                a = d;
                d = c;
                c = b;
                b = b + Integer.rotateLeft(f, MD5_S[i]);
            }
            a0 += a;
            b0 += b;
            c0 += c;
            d0 += d;
        }
        byte[] out = new byte[16];
        putLe(out, 0, a0);
        putLe(out, 4, b0);
        putLe(out, 8, c0);
        putLe(out, 12, d0);
        return out;
    }

    static byte[] sha1(byte[] message) {
        byte[] p = pad(message, 64, 8, false);
        int h0 = 0x67452301, h1 = 0xEFCDAB89, h2 = 0x98BADCFE, h3 = 0x10325476, h4 = 0xC3D2E1F0;
        int[] w = new int[80];
        for (int blk = 0; blk < p.length; blk += 64) {
            for (int t = 0; t < 16; t++) w[t] = be(p, blk + 4 * t);
            for (int t = 16; t < 80; t++) w[t] = Integer.rotateLeft(w[t - 3] ^ w[t - 8] ^ w[t - 14] ^ w[t - 16], 1);
            int a = h0, b = h1, c = h2, d = h3, e = h4;
            for (int t = 0; t < 80; t++) {
                int f;
                int k;
                if (t < 20) {
                    f = (b & c) | (~b & d);
                    k = 0x5A827999;
                } else if (t < 40) {
                    f = b ^ c ^ d;
                    k = 0x6ED9EBA1;
                } else if (t < 60) {
                    f = (b & c) | (b & d) | (c & d);
                    k = 0x8F1BBCDC;
                } else {
                    f = b ^ c ^ d;
                    k = 0xCA62C1D6;
                }
                int temp = Integer.rotateLeft(a, 5) + f + e + k + w[t];
                e = d;
                d = c;
                c = Integer.rotateLeft(b, 30);
                b = a;
                a = temp;
            }
            h0 += a;
            h1 += b;
            h2 += c;
            h3 += d;
            h4 += e;
        }
        byte[] out = new byte[20];
        putBe(out, 0, h0);
        putBe(out, 4, h1);
        putBe(out, 8, h2);
        putBe(out, 12, h3);
        putBe(out, 16, h4);
        return out;
    }

    static byte[] sha256(byte[] message) {
        byte[] p = pad(message, 64, 8, false);
        int[] h = H256.clone();
        int[] w = new int[64];
        for (int blk = 0; blk < p.length; blk += 64) {
            for (int t = 0; t < 16; t++) w[t] = be(p, blk + 4 * t);
            for (int t = 16; t < 64; t++) {
                int s0 = rotr(w[t - 15], 7) ^ rotr(w[t - 15], 18) ^ (w[t - 15] >>> 3);
                int s1 = rotr(w[t - 2], 17) ^ rotr(w[t - 2], 19) ^ (w[t - 2] >>> 10);
                w[t] = w[t - 16] + s0 + w[t - 7] + s1;
            }
            int a = h[0], b = h[1], c = h[2], d = h[3], e = h[4], f = h[5], g = h[6], hh = h[7];
            for (int t = 0; t < 64; t++) {
                int s1 = rotr(e, 6) ^ rotr(e, 11) ^ rotr(e, 25);
                int ch = (e & f) ^ (~e & g);
                int t1 = hh + s1 + ch + K256[t] + w[t];
                int s0 = rotr(a, 2) ^ rotr(a, 13) ^ rotr(a, 22);
                int maj = (a & b) ^ (a & c) ^ (b & c);
                int t2 = s0 + maj;
                hh = g;
                g = f;
                f = e;
                e = d + t1;
                d = c;
                c = b;
                b = a;
                a = t1 + t2;
            }
            h[0] += a;
            h[1] += b;
            h[2] += c;
            h[3] += d;
            h[4] += e;
            h[5] += f;
            h[6] += g;
            h[7] += hh;
        }
        byte[] out = new byte[32];
        for (int i = 0; i < 8; i++) putBe(out, 4 * i, h[i]);
        return out;
    }

    static byte[] sha512(byte[] message) {
        byte[] p = pad(message, 128, 16, false);
        long[] h = H512.clone();
        long[] w = new long[80];
        for (int blk = 0; blk < p.length; blk += 128) {
            for (int t = 0; t < 16; t++) w[t] = beLong(p, blk + 8 * t);
            for (int t = 16; t < 80; t++) {
                long s0 = rotr(w[t - 15], 1) ^ rotr(w[t - 15], 8) ^ (w[t - 15] >>> 7);
                long s1 = rotr(w[t - 2], 19) ^ rotr(w[t - 2], 61) ^ (w[t - 2] >>> 6);
                w[t] = w[t - 16] + s0 + w[t - 7] + s1;
            }
            long a = h[0], b = h[1], c = h[2], d = h[3], e = h[4], f = h[5], g = h[6], hh = h[7];
            for (int t = 0; t < 80; t++) {
                long s1 = rotr(e, 14) ^ rotr(e, 18) ^ rotr(e, 41);
                long ch = (e & f) ^ (~e & g);
                long t1 = hh + s1 + ch + K512[t] + w[t];
                long s0 = rotr(a, 28) ^ rotr(a, 34) ^ rotr(a, 39);
                long maj = (a & b) ^ (a & c) ^ (b & c);
                long t2 = s0 + maj;
                hh = g;
                g = f;
                f = e;
                e = d + t1;
                d = c;
                c = b;
                b = a;
                a = t1 + t2;
            }
            h[0] += a;
            h[1] += b;
            h[2] += c;
            h[3] += d;
            h[4] += e;
            h[5] += f;
            h[6] += g;
            h[7] += hh;
        }
        byte[] out = new byte[64];
        for (int i = 0; i < 8; i++) putBeLong(out, 8 * i, h[i]);
        return out;
    }
}
