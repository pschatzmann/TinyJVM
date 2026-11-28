package java.lang.reflect;

// A constructor of a class.
/**
 * Information about a constructor of a class, and a way to create instances with it.
 */
public final class Constructor<T> extends Executable {
    private Constructor() {
        super(null, null, null, 0, 0);
    }

    Constructor(Class<?> clazz, String descriptor, int modifiers, int index) {
        super(clazz, "<init>", descriptor, modifiers, index);
    }

    public T newInstance(Object... args) throws InstantiationException, IllegalAccessException,
            InvocationTargetException {
        Throwable[] thrown = new Throwable[1];
        Object result = newInstance0(args, thrown);
        if (thrown[0] != null) throw new InvocationTargetException(thrown[0]);
        return (T) result;
    }

    private native Object newInstance0(Object[] args, Throwable[] thrown);

    public String toString() {
        return Modifier.toString(modifiers) + (modifiers == 0 ? "" : " ")
                + clazz.getName() + parameterList();
    }
}
