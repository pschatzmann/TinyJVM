package java.security;

// No security policy is installed in TinyJVM.
public abstract class Policy {
    public static Policy getPolicy() {
        return null;
    }
}
