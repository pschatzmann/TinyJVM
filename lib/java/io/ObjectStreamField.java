package java.io;

// A serializable field (java.io.ObjectStreamField). Serialization is not supported: the declarations are kept
// only so that code which lists its fields compiles and runs.
/**
 * Describes a serializable field of a class.
 */
public class ObjectStreamField {
    private final String name;
    private final Class<?> type;

    public ObjectStreamField(String name, Class<?> type) {
        this.name = name;
        this.type = type;
    }

    public String getName() {
        return name;
    }

    public Class<?> getType() {
        return type;
    }
}
