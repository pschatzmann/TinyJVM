package java.lang.reflect;

// Shared state of Method and Constructor: the owning class, the name, the JVM
// descriptor, the access flags and the index of the method in its class.
/**
 * Common superclass of Method and Constructor, with the parameter and exception information they share.
 */
public abstract class Executable extends AccessibleObject implements Member {
    final Class<?> clazz;
    final String name;
    final String descriptor;
    final int modifiers;
    final int index;

    Executable(Class<?> clazz, String name, String descriptor, int modifiers, int index) {
        this.clazz = clazz;
        this.name = name;
        this.descriptor = descriptor;
        this.modifiers = modifiers;
        this.index = index;
    }

    public Class<?> getDeclaringClass() {
        return clazz;
    }

    // The annotations of each parameter, from the class file (src/tinyjvm/detail/Annotations.h).
    public Parameter[] getParameters() {
        Parameter[] out = new Parameter[getParameterCount()];
        for (int i = 0; i < out.length; i++) out[i] = new Parameter(this, i);
        return out;
    }

    public java.lang.annotation.Annotation[][] getParameterAnnotations() {
        return parameterAnnotations0();
    }

    private native java.lang.annotation.Annotation[][] parameterAnnotations0();

    public String getName() {
        return name;
    }

    public int getModifiers() {
        return modifiers;
    }

    public Class<?>[] getParameterTypes() {
        int count = 0;
        for (int i = 1; descriptor.charAt(i) != ')'; ) {
            i = skipType(i);
            count++;
        }
        Class<?>[] types = new Class<?>[count];
        int at = 1;
        for (int k = 0; k < count; k++) {
            int end = skipType(at);
            types[k] = typeOf(descriptor.substring(at, end));
            at = end;
        }
        return types;
    }

    public int getParameterCount() {
        return getParameterTypes().length;
    }

    // Index just past the type descriptor that starts at i.
    private int skipType(int i) {
        while (descriptor.charAt(i) == '[') i++;
        if (descriptor.charAt(i) == 'L') return descriptor.indexOf(';', i) + 1;
        return i + 1;
    }

    public boolean isSynthetic() {
        return (modifiers & 0x1000) != 0;
    }

    public boolean isVarArgs() {
        return (modifiers & 0x0080) != 0;
    }

    public java.lang.reflect.Type[] getGenericParameterTypes() {
        return GenericTypes.parameterTypes(this, getParameterTypes());
    }

    public Class<?>[] getExceptionTypes() {
        return new Class<?>[0];
    }

    String parameterList() {
        StringBuilder sb = new StringBuilder("(");
        Class<?>[] types = getParameterTypes();
        for (int i = 0; i < types.length; i++) {
            if (i > 0) sb.append(',');
            sb.append(types[i].getName());
        }
        return sb.append(')').toString();
    }
}
