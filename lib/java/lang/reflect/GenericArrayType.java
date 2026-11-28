package java.lang.reflect;

/**
 * A generic array type, such as T[] or List of String[].
 */
public interface GenericArrayType extends Type {
    Type getGenericComponentType();
}
