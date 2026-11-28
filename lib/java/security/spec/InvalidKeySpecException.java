package java.security.spec;

import java.security.GeneralSecurityException;

// The key specification is not valid (java.security.spec.InvalidKeySpecException).
public class InvalidKeySpecException extends GeneralSecurityException {
    public InvalidKeySpecException() {
        super();
    }

    public InvalidKeySpecException(String msg) {
        super(msg);
    }
}
