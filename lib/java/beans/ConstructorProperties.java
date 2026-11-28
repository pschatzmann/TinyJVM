package java.beans;

import java.lang.annotation.*;

// The parameter names of a constructor, for the properties it sets (java.beans.ConstructorProperties).
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.CONSTRUCTOR)
public @interface ConstructorProperties {
    String[] value();
}
