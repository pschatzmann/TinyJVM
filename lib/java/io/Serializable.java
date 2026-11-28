package java.io;

// Marker interface. Object serialization is not supported by TinyJVM; the
// readObject/writeObject hooks in library classes are never invoked.
/**
 * Marker interface for classes whose objects can be serialized.
 */
public interface Serializable {
}
