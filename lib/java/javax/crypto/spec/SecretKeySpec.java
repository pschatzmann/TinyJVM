package javax.crypto.spec;

import java.util.Arrays;
import javax.crypto.SecretKey;

// A secret key given as its bytes (javax.crypto.spec.SecretKeySpec).
public class SecretKeySpec implements SecretKey {
    private final byte[] key;
    private final String algorithm;

    public SecretKeySpec(byte[] key, String algorithm) {
        if (key == null || algorithm == null) throw new IllegalArgumentException("missing key or algorithm");
        if (key.length == 0) throw new IllegalArgumentException("empty key");
        this.key = key.clone();
        this.algorithm = algorithm;
    }

    public String getAlgorithm() {
        return algorithm;
    }

    public String getFormat() {
        return "RAW";
    }

    public byte[] getEncoded() {
        return key.clone();
    }

    public boolean equals(Object other) {
        return other instanceof SecretKeySpec && Arrays.equals(key, ((SecretKeySpec) other).key)
                && algorithm.equalsIgnoreCase(((SecretKeySpec) other).algorithm);
    }

    public int hashCode() {
        return Arrays.hashCode(key) ^ algorithm.toLowerCase().hashCode();
    }
}
