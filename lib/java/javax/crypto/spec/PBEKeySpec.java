package javax.crypto.spec;

import java.security.spec.KeySpec;

// A password with a salt, an iteration count and a key length (javax.crypto.spec.PBEKeySpec).
public class PBEKeySpec implements KeySpec {
    private char[] password;
    private final byte[] salt;
    private final int iterationCount;
    private final int keyLength;

    public PBEKeySpec(char[] password, byte[] salt, int iterationCount, int keyLength) {
        this.password = password == null ? new char[0] : password.clone();
        this.salt = salt == null ? null : salt.clone();
        this.iterationCount = iterationCount;
        this.keyLength = keyLength;
    }

    public PBEKeySpec(char[] password) {
        this(password, null, 0, 0);
    }

    public final char[] getPassword() {
        return password.clone();
    }

    public final byte[] getSalt() {
        return salt == null ? null : salt.clone();
    }

    public final int getIterationCount() {
        return iterationCount;
    }

    public final int getKeyLength() {
        return keyLength;
    }

    public final void clearPassword() {
        for (int i = 0; i < password.length; i++) {
            password[i] = 0;
        }
    }
}
