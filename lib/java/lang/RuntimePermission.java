package java.lang;

// A permission for a runtime operation (java.lang.RuntimePermission). The VM checks no permissions.
public final class RuntimePermission extends java.security.Permission {
    public RuntimePermission(String name) {
        super(name);
    }

    public RuntimePermission(String name, String actions) {
        super(name);
    }
}
