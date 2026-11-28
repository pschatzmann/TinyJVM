package java.net;

// Supplies the credentials of a network request (java.net.Authenticator). The VM asks no one.
/**
 * Supplies user names and passwords for network authentication.
 */
public abstract class Authenticator {
    protected Authenticator() {
    }

    public enum RequestorType {
        PROXY, SERVER
    }

    private static Authenticator theAuthenticator;

    public static synchronized void setDefault(Authenticator a) {
        theAuthenticator = a;
    }

    protected PasswordAuthentication getPasswordAuthentication() {
        return null;
    }

    // The VM asks for no credentials: no authentication is given.
    public static PasswordAuthentication requestPasswordAuthentication(String host, InetAddress addr, int port,
            String protocol, String prompt, String scheme, URL url, RequestorType reqType) {
        return null;
    }
}
