package java.lang.invoke;

// The result of a lambda factory (LambdaMetafactory): its target handle creates the lambda objects.
public class CallSite {
    private final MethodHandle target;

    CallSite(MethodHandle target) {
        this.target = target;
    }

    public MethodHandle getTarget() {
        return target;
    }
}
