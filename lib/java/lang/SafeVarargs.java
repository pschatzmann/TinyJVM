package java.lang;

import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;

// Marks a varargs method as not heap-polluting (java.lang.SafeVarargs).
/**
 * Asserts that a varargs method does not misuse its generic parameters.
 */
@Retention(RetentionPolicy.RUNTIME)
public @interface SafeVarargs {
}
