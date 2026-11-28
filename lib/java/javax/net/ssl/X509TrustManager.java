package javax.net.ssl;

import java.security.cert.X509Certificate;

// Decides whether certificate chains are trusted (javax.net.ssl.X509TrustManager).
public interface X509TrustManager extends TrustManager {
    void checkClientTrusted(X509Certificate[] chain, String authType) throws java.security.cert.CertificateException;

    void checkServerTrusted(X509Certificate[] chain, String authType) throws java.security.cert.CertificateException;

    X509Certificate[] getAcceptedIssuers();
}
