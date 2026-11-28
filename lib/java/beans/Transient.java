package java.beans;

import java.lang.annotation.*;

// A property that is not persistent (java.beans.Transient).
@Retention(RetentionPolicy.RUNTIME)
public @interface Transient {
    boolean value() default true;
}
