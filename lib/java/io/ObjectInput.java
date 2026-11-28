package java.io;

// Object serialization is not supported; these interfaces exist for Externalizable.
/**
 * Interface for reading objects and primitive values from a stream.
 */
public interface ObjectInput extends DataInput {
    Object readObject() throws ClassNotFoundException, IOException;
}
