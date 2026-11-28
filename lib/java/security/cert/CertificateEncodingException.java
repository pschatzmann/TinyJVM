package java.security.cert;

// A certificate cannot be encoded (java.security.cert.CertificateEncodingException).
/**
 * Thrown when a certificate cannot be encoded.
 */
public class CertificateEncodingException extends CertificateException {
    public CertificateEncodingException(String msg) {
        super(msg);
    }
}
