package java.security;

/**
 * A computation run with privileges. Without a security policy it runs directly.
 */
public interface PrivilegedAction<T> {
    T run();
}
