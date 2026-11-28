package java.security;

// No security policy is installed in TinyJVM.
/**
 * The security policy. The VM has no policy, so it grants all permissions.
 */
public abstract class Policy {
    public static Policy getPolicy() {
        return null;
    }
}
