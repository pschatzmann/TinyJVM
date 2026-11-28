package java.io;

/**
 * Interface for writing objects and primitive values to a stream.
 */
public interface ObjectOutput extends DataOutput {
    void writeObject(Object obj) throws IOException;
}
