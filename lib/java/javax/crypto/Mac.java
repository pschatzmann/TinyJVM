package javax.crypto;

import java.security.Hashes;
import java.security.InvalidKeyException;
import java.security.Key;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;

// The message authentication code of HMAC (javax.crypto.Mac): HmacMD5, HmacSHA1, HmacSHA256 and HmacSHA512,
// computed as H((K ^ opad) || H((K ^ ipad) || message)) over the message collected by update.
public class Mac {
    private final String algorithm;
    private final String digest;
    private byte[] key;
    private byte[] message = new byte[0];

    private Mac(String algorithm, String digest) {
        this.algorithm = algorithm;
        this.digest = digest;
    }

    public static Mac getInstance(String algorithm) throws NoSuchAlgorithmException {
        if (algorithm.equals("HmacMD5")) return new Mac(algorithm, "MD5");
        if (algorithm.equals("HmacSHA1")) return new Mac(algorithm, "SHA-1");
        if (algorithm.equals("HmacSHA256")) return new Mac(algorithm, "SHA-256");
        if (algorithm.equals("HmacSHA512")) return new Mac(algorithm, "SHA-512");
        throw new NoSuchAlgorithmException("Algorithm " + algorithm + " not available");
    }

    public final String getAlgorithm() {
        return algorithm;
    }

    public final int getMacLength() {
        return Hashes.digestLength(digest);
    }

    public final void init(Key key) throws InvalidKeyException {
        if (key == null) throw new InvalidKeyException("Missing key data");
        byte[] bytes = key.getEncoded();
        if (bytes == null) throw new InvalidKeyException("Missing key data");
        this.key = bytes.clone();
        reset();
    }

    public final void update(byte input) {
        update(new byte[] { input }, 0, 1);
    }

    public final void update(byte[] input) {
        update(input, 0, input.length);
    }

    public final void update(byte[] input, int offset, int len) {
        if (key == null) throw new IllegalStateException("Mac not initialized");
        byte[] grown = Arrays.copyOf(message, message.length + len);
        System.arraycopy(input, offset, grown, message.length, len);
        message = grown;
    }

    public final byte[] doFinal() {
        if (key == null) throw new IllegalStateException("Mac not initialized");
        int block = Hashes.blockSize(digest);
        byte[] k = key;
        if (k.length > block) k = hash(k);
        byte[] keyBlock = Arrays.copyOf(k, block);
        byte[] inner = new byte[block + message.length];
        byte[] outer = new byte[block];
        for (int i = 0; i < block; i++) {
            inner[i] = (byte) (keyBlock[i] ^ 0x36);
            outer[i] = (byte) (keyBlock[i] ^ 0x5c);
        }
        System.arraycopy(message, 0, inner, block, message.length);
        byte[] innerHash = hash(inner);
        byte[] outerInput = new byte[block + innerHash.length];
        System.arraycopy(outer, 0, outerInput, 0, block);
        System.arraycopy(innerHash, 0, outerInput, block, innerHash.length);
        reset();
        return hash(outerInput);
    }

    public final byte[] doFinal(byte[] input) {
        update(input);
        return doFinal();
    }

    public final void reset() {
        message = new byte[0];
    }

    private byte[] hash(byte[] data) {
        try {
            return Hashes.digest(digest, data);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e.getMessage());
        }
    }
}
