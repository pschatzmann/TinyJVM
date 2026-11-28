package java.io;

// Java serialization is not supported: a descriptor has no fields. It exists so that code which looks up the
// fields of its classes (static initializers of serializable classes, for instance) runs.
/**
 * Describes the serialized form of a class: its name, serial version and fields.
 */
public class ObjectStreamClass {
    private final Class<?> cl;

    private ObjectStreamClass(Class<?> cl) {
        this.cl = cl;
    }

    public static ObjectStreamClass lookup(Class<?> cl) {
        return new ObjectStreamClass(cl);
    }

    public String getName() {
        return cl.getName();
    }

    public Class<?> forClass() {
        return cl;
    }

    public ObjectStreamField[] getFields() {
        return new ObjectStreamField[0];
    }
}
