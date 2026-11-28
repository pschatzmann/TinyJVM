package java.lang.reflect;

/**
 * A wildcard type argument, such as ? extends Number.
 */
public interface WildcardType extends Type {
    Type[] getUpperBounds();

    Type[] getLowerBounds();
}
