package java.security;

// An action that may throw a checked exception (java.security.PrivilegedExceptionAction).
public interface PrivilegedExceptionAction<T> {
    T run() throws Exception;
}
