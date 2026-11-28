package java.security.cert;

// A certificate cannot be encoded (java.security.cert.CertificateEncodingException).
public class CertificateEncodingException extends CertificateException {
    public CertificateEncodingException(String msg) {
        super(msg);
    }
}
