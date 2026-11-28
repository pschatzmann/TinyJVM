package java.security.cert;

// A certificate (java.security.cert.Certificate). Certificates are not parsed by the VM.
/**
 * Base class of the certificates, which bind a public key to an identity.
 */
public abstract class Certificate {
    protected Certificate() {
    }

    public abstract byte[] getEncoded() throws CertificateEncodingException;
}
