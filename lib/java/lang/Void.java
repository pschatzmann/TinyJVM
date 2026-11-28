package java.lang;

/**
 * Uninhabitable placeholder class for the Void.TYPE value, used where a type is needed but no value.
 */
public final class Void {
    public static final Class<Void> TYPE = (Class<Void>) Primitives.of("void");

    private Void() {}
}
