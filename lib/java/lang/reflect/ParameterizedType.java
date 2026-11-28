package java.lang.reflect;

// Generic signatures are not read from the class files: these types exist for code
// that refers to them, and TinyJVM never creates instances.
/**
 * A generic type with type arguments, such as List of String.
 */
public interface ParameterizedType extends Type {
    Type[] getActualTypeArguments();

    Type getRawType();

    Type getOwnerType();
}
