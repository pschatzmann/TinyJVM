package java.security.cert;

// A certificate problem (java.security.cert.CertificateException).
/**
 * Common superclass of the certificate exceptions.
 */
public class CertificateException extends java.security.GeneralSecurityException {
    public CertificateException() {
        super();
    }

    public CertificateException(String msg) {
        super(msg);
    }
}
