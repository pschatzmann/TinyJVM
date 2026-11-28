package java.lang.annotation;

/**
 * Marks an annotation type whose uses are included in generated documentation.
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.ANNOTATION_TYPE)
public @interface Documented {
}
