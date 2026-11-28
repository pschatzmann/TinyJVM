package java.lang.invoke;

// The type of a method handle (java.lang.invoke.MethodType): the return and parameter classes.
/**
 * The parameter and return types of a method handle.
 */
public final class MethodType {
    private final Class<?> returnType;
    private final Class<?>[] parameterTypes;

    private MethodType(Class<?> returnType, Class<?>[] parameterTypes) {
        this.returnType = returnType;
        this.parameterTypes = parameterTypes;
    }

    public static MethodType methodType(Class<?> returnType) {
        return new MethodType(returnType, new Class<?>[0]);
    }

    public static MethodType methodType(Class<?> returnType, Class<?> ptype0) {
        return new MethodType(returnType, new Class<?>[] { ptype0 });
    }

    public static MethodType methodType(Class<?> returnType, Class<?> ptype0, Class<?>[] ptypes) {
        Class<?>[] all = new Class<?>[ptypes.length + 1];
        all[0] = ptype0;
        System.arraycopy(ptypes, 0, all, 1, ptypes.length);
        return new MethodType(returnType, all);
    }

    public static MethodType methodType(Class<?> returnType, Class<?>... parameterTypes) {
        return new MethodType(returnType, parameterTypes.clone());
    }

    public Class<?> returnType() {
        return returnType;
    }

    public Class<?>[] parameterArray() {
        return parameterTypes.clone();
    }

    // The JVM descriptor of the type, e.g. "(ILjava/lang/String;)V".
    public String toMethodDescriptorString() {
        return "(" + parametersDescriptor() + ")" + descriptor(returnType);
    }

    // The descriptors of the parameters, without the parentheses.
    String parametersDescriptor() {
        StringBuilder sb = new StringBuilder();
        for (Class<?> p : parameterTypes) {
            sb.append(descriptor(p));
        }
        return sb.toString();
    }

    static String descriptor(Class<?> c) {
        if (c.isPrimitive()) {
            String n = c.getName();
            if (n.equals("void")) return "V";
            if (n.equals("int")) return "I";
            if (n.equals("long")) return "J";
            if (n.equals("double")) return "D";
            if (n.equals("float")) return "F";
            if (n.equals("boolean")) return "Z";
            if (n.equals("char")) return "C";
            if (n.equals("byte")) return "B";
            return "S";
        }
        String name = c.getName().replace('.', '/');
        return c.isArray() ? name : "L" + name + ";";
    }
}
