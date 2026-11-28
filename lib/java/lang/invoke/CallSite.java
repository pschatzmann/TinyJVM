package java.lang.invoke;

// The result of a lambda factory (LambdaMetafactory): its target handle creates the lambda objects.
/**
 * The target of an invokedynamic call site, which holds a method handle.
 */
public class CallSite {
    private final MethodHandle target;

    CallSite(MethodHandle target) {
        this.target = target;
    }

    public MethodHandle getTarget() {
        return target;
    }
}
