package java.lang.invoke;

// Native method handle creation (see src/tinyjvm/Builtins.h). Targets are pointers held in MethodHandle.
final class MethodHandleNative {
    static final int STATIC = 0;
    static final int VIRTUAL = 1;
    static final int CONSTRUCTOR = 2;

    private MethodHandleNative() {
    }

    // The target of a method of refc with the given name and descriptor, or 0 when there is none.
    static native long find(Class<?> refc, String name, String desc, int kind);

    // A lambda factory: its captured values are the parameters of siteDesc, its interface the return type.
    static native long lambda(String siteDesc, String samName, String samDesc, long target);
}
