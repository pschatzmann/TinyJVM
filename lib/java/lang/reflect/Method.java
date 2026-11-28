package java.lang.reflect;

// A method of a class. invoke() boxes and unboxes the arguments and the result.
/**
 * Information about a method of a class, and a way to invoke it.
 */
public final class Method extends Executable {
    private Method() {
        super(null, null, null, 0, 0);
    }

    Method(Class<?> clazz, String name, String descriptor, int modifiers, int index) {
        super(clazz, name, descriptor, modifiers, index);
    }

    public Class<?> getReturnType() {
        return typeOf(descriptor.substring(descriptor.indexOf(')') + 1));
    }

    public TypeVariable<?>[] getTypeParameters() {
        return GenericTypes.methodTypeParameters(this);
    }

    public boolean isBridge() {
        return false;
    }

    public java.lang.reflect.Type getGenericReturnType() {
        return GenericTypes.returnType(this);
    }

    public Object invoke(Object obj, Object... args) throws IllegalAccessException, InvocationTargetException {
        Throwable[] thrown = new Throwable[1];
        Object result = invoke0(obj, args, thrown);
        if (thrown[0] != null) throw new InvocationTargetException(thrown[0]);
        return result;
    }

    private native Object invoke0(Object obj, Object[] args, Throwable[] thrown);

    public String toString() {
        return Modifier.toString(modifiers) + (modifiers == 0 ? "" : " ")
                + getReturnType().getName() + " " + clazz.getName() + "." + name + parameterList();
    }
}
