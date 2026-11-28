package java.security;

// A message digest (java.security.MessageDigest): MD5, SHA-1, SHA-256 and SHA-512. The input is collected and the
// digest is computed when it is taken (see Hashes).
/**
 * Computes a message digest, such as SHA-256, of data.
 */
public class MessageDigest {
    private final String algorithm;
    private byte[] input = new byte[0];
    private int length;

    private MessageDigest(String algorithm) {
        this.algorithm = algorithm;
    }

    public static MessageDigest getInstance(String algorithm) throws NoSuchAlgorithmException {
        String name = algorithm.toUpperCase();
        if (name.equals("SHA") || name.equals("SHA1")) name = "SHA-1";
        if (name.equals("SHA256")) name = "SHA-256";
        if (name.equals("SHA512")) name = "SHA-512";
        if (!name.equals("MD5") && !name.equals("SHA-1") && !name.equals("SHA-256") && !name.equals("SHA-512")) {
            throw new NoSuchAlgorithmException(algorithm + " MessageDigest not available");
        }
        return new MessageDigest(name);
    }

    public final String getAlgorithm() {
        return algorithm;
    }

    public final int getDigestLength() {
        return Hashes.digestLength(algorithm);
    }

    public void update(byte input0) {
        append(new byte[] { input0 }, 0, 1);
    }

    public void update(byte[] data) {
        append(data, 0, data.length);
    }

    public void update(byte[] data, int offset, int len) {
        append(data, offset, len);
    }

    private void append(byte[] data, int offset, int len) {
        if (length + len > input.length) {
            byte[] grown = new byte[Math.max(input.length * 2, length + len)];
            System.arraycopy(input, 0, grown, 0, length);
            input = grown;
        }
        System.arraycopy(data, offset, input, length, len);
        length += len;
    }

    public byte[] digest() {
        byte[] message = new byte[length];
        System.arraycopy(input, 0, message, 0, length);
        reset();
        try {
            return Hashes.digest(algorithm, message);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e.getMessage());
        }
    }

    public byte[] digest(byte[] data) {
        update(data);
        return digest();
    }

    public void reset() {
        input = new byte[0];
        length = 0;
    }

    public static boolean isEqual(byte[] a, byte[] b) {
        if (a == b) return true;
        if (a == null || b == null || a.length != b.length) return false;
        int diff = 0;
        for (int i = 0; i < a.length; i++) diff |= a[i] ^ b[i];
        return diff == 0;
    }

    public String toString() {
        return algorithm + " Message Digest from TinyJVM, <initialized>";
    }
}
