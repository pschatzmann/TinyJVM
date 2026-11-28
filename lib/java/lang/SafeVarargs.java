package java.lang;

import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;

// Marks a varargs method as not heap-polluting (java.lang.SafeVarargs).
@Retention(RetentionPolicy.RUNTIME)
public @interface SafeVarargs {
}
