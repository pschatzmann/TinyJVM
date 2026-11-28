package java.lang.invoke;

// Lambda factories for code that calls the bootstrap method directly (the invokedynamic sites are handled by
// the VM). The factory's target creates objects of a class generated for the interface.
/**
 * Creates the objects that implement a functional interface for a lambda or method reference.
 */
public final class LambdaMetafactory {
    private LambdaMetafactory() {
    }

    public static CallSite metafactory(MethodHandles.Lookup caller, String invokedName, MethodType invokedType,
            MethodType samMethodType, MethodHandle implMethod, MethodType instantiatedMethodType) {
        if (implMethod.bound.length != 0) {
            throw new UnsupportedOperationException("a bound implementation handle");
        }
        long t = MethodHandleNative.lambda(invokedType.toMethodDescriptorString(), invokedName,
                samMethodType.toMethodDescriptorString(), implMethod.target);
        return new CallSite(new MethodHandle(t, new Object[0]));
    }
}
