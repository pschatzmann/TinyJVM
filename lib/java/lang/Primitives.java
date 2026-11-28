package java.lang;

// Primitive type class objects (int.class, ...). The implementation is native:
// the VM keeps one Class object per primitive type name.
final class Primitives {
    private Primitives() {}

    static native Class<?> of(String name);
}
