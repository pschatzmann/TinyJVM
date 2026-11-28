package java.io;

// Object serialization is not supported; these interfaces exist for Externalizable.
public interface ObjectInput extends DataInput {
    Object readObject() throws ClassNotFoundException, IOException;
}
