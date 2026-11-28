package java.lang;

import java.lang.annotation.*;

// Marks an interface with a single abstract method (java.lang.FunctionalInterface).
/**
 * Marks an interface that has exactly one abstract method and can be the target of a lambda.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface FunctionalInterface {
}
