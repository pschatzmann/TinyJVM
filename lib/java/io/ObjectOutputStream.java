package java.io;

// Object serialization is not supported by TinyJVM. These stubs exist so that
// library code which refers to the serialization API still compiles; every
// operation throws IOException.
/**
 * Writes objects and primitive values to a byte stream, so that they can be read back.
 */
public class ObjectOutputStream {
    public void close() throws IOException {
    }

    public void writeUTF(String s) throws IOException {
        throw new IOException("object streams are not supported");
    }

    public static class PutField {
        public void put(String name, int value) { }
    }

    public PutField putFields() throws IOException { throw unsupported(); }
    public void writeFields() throws IOException { throw unsupported(); }
    private static IOException unsupported() {
        return new IOException("object serialization is not supported");
    }

    public void defaultWriteObject() throws IOException { throw unsupported(); }
    public void writeObject(Object o) throws IOException { throw unsupported(); }
    public void writeInt(int v) throws IOException { throw unsupported(); }
    public void writeLong(long v) throws IOException { throw unsupported(); }
    public void writeFloat(float v) throws IOException { throw unsupported(); }
    public void writeDouble(double v) throws IOException { throw unsupported(); }
    public void writeBoolean(boolean v) throws IOException { throw unsupported(); }
    public void writeByte(int v) throws IOException { throw unsupported(); }
    public void writeShort(int v) throws IOException { throw unsupported(); }
    public void writeChar(int v) throws IOException { throw unsupported(); }
    public void flush() throws IOException { throw unsupported(); }

    public void reset() throws IOException {
    }
}
