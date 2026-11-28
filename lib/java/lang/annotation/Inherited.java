package java.lang.annotation;

/**
 * Marks an annotation type whose instances are inherited by subclasses.
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.ANNOTATION_TYPE)
public @interface Inherited {
}
