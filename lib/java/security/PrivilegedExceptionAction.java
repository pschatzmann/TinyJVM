package java.security;

// An action that may throw a checked exception (java.security.PrivilegedExceptionAction).
/**
 * A computation that can throw a checked exception, run with privileges.
 */
public interface PrivilegedExceptionAction<T> {
    T run() throws Exception;
}
