package java.security.cert;

// A certificate (java.security.cert.Certificate). Certificates are not parsed by the VM.
public abstract class Certificate {
    protected Certificate() {
    }

    public abstract byte[] getEncoded() throws CertificateEncodingException;
}
