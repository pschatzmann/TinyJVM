package java.lang.annotation;

// Base interface of all annotation types. Annotations are not visible at run time
// (there is no reflection), so only their declarations are compiled.
/**
 * Common interface of all annotation types.
 */
public interface Annotation {
    boolean equals(Object obj);

    int hashCode();

    String toString();

    Class<? extends Annotation> annotationType();
}
