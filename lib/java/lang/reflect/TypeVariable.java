package java.lang.reflect;

/**
 * A type variable declared in a generic class, method or interface, such as T in List of T.
 */
public interface TypeVariable<D extends GenericDeclaration> extends Type {
    Type[] getBounds();

    D getGenericDeclaration();

    String getName();
}
