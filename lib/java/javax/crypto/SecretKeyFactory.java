package javax.crypto;

import java.security.NoSuchAlgorithmException;
import java.security.spec.InvalidKeySpecException;
import java.security.spec.KeySpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;

// Converts key specifications to keys (javax.crypto.SecretKeyFactory). PBKDF2 with HMAC is supported.
public class SecretKeyFactory {
    private final String algorithm;
    private final String hmac;

    private SecretKeyFactory(String algorithm, String hmac) {
        this.algorithm = algorithm;
        this.hmac = hmac;
    }

    public static SecretKeyFactory getInstance(String algorithm) throws NoSuchAlgorithmException {
        if ("PBKDF2WithHmacSHA1".equals(algorithm)) return new SecretKeyFactory(algorithm, "HmacSHA1");
        if ("PBKDF2WithHmacSHA256".equals(algorithm)) return new SecretKeyFactory(algorithm, "HmacSHA256");
        if ("PBKDF2WithHmacSHA512".equals(algorithm)) return new SecretKeyFactory(algorithm, "HmacSHA512");
        throw new NoSuchAlgorithmException(algorithm + " SecretKeyFactory not available");
    }

    public final String getAlgorithm() {
        return algorithm;
    }

    public final SecretKey generateSecret(KeySpec keySpec) throws InvalidKeySpecException {
        if (!(keySpec instanceof PBEKeySpec)) {
            throw new InvalidKeySpecException("Invalid key spec");
        }
        PBEKeySpec spec = (PBEKeySpec) keySpec;
        byte[] salt = spec.getSalt();
        if (salt == null || spec.getIterationCount() <= 0 || spec.getKeyLength() <= 0) {
            throw new InvalidKeySpecException("Salt, iteration count and key length are required");
        }
        byte[] password = new String(spec.getPassword()).getBytes(java.nio.charset.StandardCharsets.UTF_8);
        try {
            byte[] key = pbkdf2(password, salt, spec.getIterationCount(), spec.getKeyLength() / 8);
            return new SecretKeySpec(key, algorithm);
        } catch (java.security.GeneralSecurityException e) {
            throw new InvalidKeySpecException(e.getMessage());
        }
    }

    // PBKDF2 (RFC 8018): T_i = U_1 xor ... xor U_c, with U_1 = PRF(P, S || INT(i)) and U_j = PRF(P, U_{j-1}).
    private byte[] pbkdf2(byte[] password, byte[] salt, int iterations, int length)
            throws java.security.GeneralSecurityException {
        Mac mac = Mac.getInstance(hmac);
        mac.init(new SecretKeySpec(password, hmac));
        int hashLen = mac.getMacLength();
        byte[] out = new byte[length];
        int blocks = (length + hashLen - 1) / hashLen;
        for (int block = 1; block <= blocks; block++) {
            mac.update(salt);
            mac.update(new byte[] {(byte) (block >>> 24), (byte) (block >>> 16), (byte) (block >>> 8), (byte) block});
            byte[] u = mac.doFinal();
            byte[] t = u.clone();
            for (int j = 1; j < iterations; j++) {
                u = mac.doFinal(u);
                for (int k = 0; k < t.length; k++) {
                    t[k] ^= u[k];
                }
            }
            int offset = (block - 1) * hashLen;
            System.arraycopy(t, 0, out, offset, Math.min(hashLen, length - offset));
        }
        return out;
    }
}
