package java.security.cert;

// A certificate problem (java.security.cert.CertificateException).
public class CertificateException extends java.security.GeneralSecurityException {
    public CertificateException() {
        super();
    }

    public CertificateException(String msg) {
        super(msg);
    }
}
