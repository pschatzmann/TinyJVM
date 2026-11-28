package java.net;

// A user name and password (java.net.PasswordAuthentication).
/**
 * A user name and password pair for network authentication.
 */
public final class PasswordAuthentication {
    private final String userName;
    private final char[] password;

    public PasswordAuthentication(String userName, char[] password) {
        this.userName = userName;
        this.password = password.clone();
    }

    public String getUserName() {
        return userName;
    }

    public char[] getPassword() {
        return password.clone();
    }
}
