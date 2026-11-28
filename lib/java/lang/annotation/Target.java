package java.lang.annotation;

/**
 * Specifies the program elements to which an annotation type applies.
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.ANNOTATION_TYPE)
public @interface Target {
    ElementType[] value();
}
