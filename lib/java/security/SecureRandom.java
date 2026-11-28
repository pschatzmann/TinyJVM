package java.security;

// A random number generator from the platform's entropy source (java.security.SecureRandom): /dev/urandom on the
// host, esp_fill_random on the ESP32, or the source a sketch registers (TinyJVM::setEntropySource). Its output is
// not seeded: the seed arguments are accepted and ignored, as the platform always supplies fresh entropy.
// getInstance answers for the platform's generator names ("NativePRNG", "DEFAULT"); other algorithms are refused.
/**
 * A random number generator whose numbers come from the platform's entropy source.
 */
public class SecureRandom extends java.util.Random {
    public SecureRandom() {
        super(0L);
    }

    public SecureRandom(byte[] seed) {
        super(0L);
    }

    public static SecureRandom getInstance(String algorithm) throws NoSuchAlgorithmException {
        if ("NativePRNG".equals(algorithm) || "DEFAULT".equals(algorithm)) return new SecureRandom();
        throw new NoSuchAlgorithmException(algorithm + " SecureRandom is not available");
    }

    public static SecureRandom getInstanceStrong() throws NoSuchAlgorithmException {
        return new SecureRandom();
    }

    public String getAlgorithm() {
        return "NativePRNG";
    }

    // The bits come from the entropy source, not from a generator state.
    protected int next(int bits) {
        byte[] b = new byte[4];
        fill(b);
        int v = ((b[0] & 0xFF) << 24) | ((b[1] & 0xFF) << 16) | ((b[2] & 0xFF) << 8) | (b[3] & 0xFF);
        return bits == 32 ? v : v >>> (32 - bits);
    }

    public void nextBytes(byte[] bytes) {
        fill(bytes);
    }

    // The seed is ignored: the output is never seeded.
    public void setSeed(long seed) {
    }

    public void setSeed(byte[] seed) {
    }

    public byte[] generateSeed(int numBytes) {
        byte[] out = new byte[numBytes];
        fill(out);
        return out;
    }

    private static void fill(byte[] bytes) {
        if (!entropy(bytes)) throw new IllegalStateException("no entropy source on this device");
    }

    // Fills the array from the entropy source. False if there is none.
    private static native boolean entropy(byte[] bytes);
}
