package java.lang.reflect;

// A parameter of a method (java.lang.reflect.Parameter). The names are the synthetic arg0, arg1, ... (the class
// files do not record the names by default).
/**
 * Information about a parameter of an executable: its name, type and modifiers.
 */
public final class Parameter {
    private final Executable executable;
    private final int index;

    Parameter(Executable executable, int index) {
        this.executable = executable;
        this.index = index;
    }

    public String getName() {
        return "arg" + index;
    }

    public Class<?> getType() {
        return executable.getParameterTypes()[index];
    }

    public Type getParameterizedType() {
        return executable.getGenericParameterTypes()[index];
    }

    public int getModifiers() {
        return 0;
    }

    public boolean isNamePresent() {
        return false;
    }

    public java.lang.annotation.Annotation[] getAnnotations() {
        return executable.getParameterAnnotations()[index];
    }

    public String toString() {
        return getType().getName() + " " + getName();
    }
}
