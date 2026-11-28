package java.lang.invoke;

// A method handle: a static, virtual or constructor method, or a lambda factory, with leading arguments
// bound by bindTo. The VM creates the targets (see MethodHandles and LambdaMetafactory). invoke and
// invokeExact are signature polymorphic: the VM passes the call site's arguments to the target as they are.
/**
 * A typed reference to a method, which can be invoked with invoke or invokeExact.
 */
public class MethodHandle {
    // The VM's target record (a pointer, see src/tinyjvm/detail/MethodHandles.h).
    final long target;
    // The leading arguments, bound by bindTo.
    final Object[] bound;

    MethodHandle(long target, Object[] bound) {
        this.target = target;
        this.bound = bound;
    }

    public final native Object invoke(Object... args);

    public final native Object invokeExact(Object... args);

    public MethodHandle bindTo(Object x) {
        Object[] more = new Object[bound.length + 1];
        System.arraycopy(bound, 0, more, 0, bound.length);
        more[bound.length] = x;
        return new MethodHandle(target, more);
    }
}
