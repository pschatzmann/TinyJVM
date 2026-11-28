package javax.net.ssl;

// The peer is not verified (javax.net.ssl.SSLPeerUnverifiedException).
public class SSLPeerUnverifiedException extends SSLException {
    public SSLPeerUnverifiedException(String reason) {
        super(reason);
    }
}
