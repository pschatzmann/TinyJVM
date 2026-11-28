package java.lang.annotation;

/**
 * Specifies how long annotations of an annotation type are kept.
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.ANNOTATION_TYPE)
public @interface Retention {
    RetentionPolicy value();
}
