package java.lang;

// A module (java.lang.Module). The VM has no module system: every class is in the unnamed module.
/**
 * Represents a module. Classes of this VM are all in the unnamed module, so isNamed() is false.
 */
public final class Module {
    private static final Module UNNAMED = new Module();

    private Module() {
    }

    // The module of every class (called by Class.getModule).
    public static Module unnamed() {
        return UNNAMED;
    }

    public boolean isNamed() {
        return false;
    }

    public String getName() {
        return null;
    }

    public java.lang.module.ModuleDescriptor getDescriptor() {
        return null;
    }

    public ClassLoader getClassLoader() {
        return null;
    }

    public String toString() {
        return "unnamed module";
    }
}
