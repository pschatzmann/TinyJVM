package java.lang.annotation;

/**
 * Marks an annotation type that can be applied more than once to the same element.
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.ANNOTATION_TYPE)
public @interface Repeatable {
    Class<? extends Annotation> value();
}
