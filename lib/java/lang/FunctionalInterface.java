package java.lang;

import java.lang.annotation.*;

// Marks an interface with a single abstract method (java.lang.FunctionalInterface).
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface FunctionalInterface {
}
