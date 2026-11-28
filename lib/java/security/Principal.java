package java.security;

// A principal of a subject (java.security.Principal).
public interface Principal {
    boolean equals(Object another);

    String toString();

    int hashCode();

    String getName();
}
