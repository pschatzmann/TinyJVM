package javax.net.ssl;

// Decides whether the host name of a connection matches its peer (javax.net.ssl.HostnameVerifier).
public interface HostnameVerifier {
    boolean verify(String hostname, SSLSession session);
}
