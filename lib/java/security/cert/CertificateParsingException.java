package java.security.cert;

// A certificate cannot be parsed (java.security.cert.CertificateParsingException).
public class CertificateParsingException extends CertificateException {
    public CertificateParsingException(String msg) {
        super(msg);
    }
}
