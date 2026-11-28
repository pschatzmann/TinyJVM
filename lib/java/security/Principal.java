package java.security;

// A principal of a subject (java.security.Principal).
/**
 * A principal, the identity of a subject, such as a user name.
 */
public interface Principal {
    boolean equals(Object another);

    String toString();

    int hashCode();

    String getName();
}
