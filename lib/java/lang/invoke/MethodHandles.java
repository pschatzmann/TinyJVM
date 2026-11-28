package java.lang.invoke;

// Method handles of the methods of a class (java.lang.invoke.MethodHandles). The lookups find public and
// non-public methods alike: the VM does not check access.
/**
 * Factory methods that create method handles and look up methods, fields and constructors.
 */
public class MethodHandles {
    private MethodHandles() {
    }

    public static Lookup lookup() {
        return new Lookup();
    }

    public static final class Lookup {
        private Lookup() {
        }

        public Class<?> lookupClass() {
            return Object.class;
        }

        public MethodHandle findStatic(Class<?> refc, String name, MethodType type)
                throws NoSuchMethodException, IllegalAccessException {
            return find(refc, name, type.toMethodDescriptorString(), MethodHandleNative.STATIC);
        }

        public MethodHandle findVirtual(Class<?> refc, String name, MethodType type)
                throws NoSuchMethodException, IllegalAccessException {
            return find(refc, name, type.toMethodDescriptorString(), MethodHandleNative.VIRTUAL);
        }

        public MethodHandle findConstructor(Class<?> refc, MethodType type)
                throws NoSuchMethodException, IllegalAccessException {
            return find(refc, "<init>", "(" + type.parametersDescriptor() + ")V", MethodHandleNative.CONSTRUCTOR);
        }

        private static MethodHandle find(Class<?> refc, String name, String desc, int kind)
                throws NoSuchMethodException {
            long target = MethodHandleNative.find(refc, name, desc, kind);
            if (target == 0) {
                throw new NoSuchMethodException(refc.getName() + "." + name + desc);
            }
            return new MethodHandle(target, new Object[0]);
        }
    }
}
