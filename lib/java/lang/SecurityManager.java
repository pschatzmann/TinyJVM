package java.lang;

// The security manager (java.lang.SecurityManager). The VM installs none: System.getSecurityManager() is null.
// The checks are no-ops, so that code which calls them (as java.net.URL does) runs.
/**
 * Checks whether an operation is allowed. The VM has no security policy, so the checks always pass.
 */
public class SecurityManager {
    public SecurityManager() {
    }

    public void checkSetFactory() {
    }

    public void checkConnect(String host, int port) {
    }

    public void checkConnect(String host, int port, Object context) {
    }

    public void checkPermission(java.security.Permission perm) {
    }

    public void checkPermission(java.security.Permission perm, Object context) {
    }

    // The VM keeps no frames: the classes of the calling methods are not known.
    protected Class<?>[] getClassContext() {
        return new Class<?>[0];
    }
}
