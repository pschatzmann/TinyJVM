package java.io;

// Object serialization is not supported by TinyJVM. These stubs exist so that
// library code which refers to the serialization API still compiles; every
// operation throws IOException.
/**
 * Reads objects and primitive values that ObjectOutputStream wrote.
 */
public class ObjectInputStream {
    public void close() throws IOException {
    }

    public String readUTF() throws IOException {
        throw new IOException("object streams are not supported");
    }

    public static class GetField {
        public int get(String name, int defaultValue) { return defaultValue; }
    }

    private static IOException unsupported() {
        return new IOException("object serialization is not supported");
    }

    public void defaultReadObject() throws IOException, ClassNotFoundException { throw unsupported(); }
    public GetField readFields() throws IOException, ClassNotFoundException { throw unsupported(); }
    public Object readObject() throws IOException, ClassNotFoundException { throw unsupported(); }
    public int readInt() throws IOException { throw unsupported(); }
    public long readLong() throws IOException { throw unsupported(); }
    public float readFloat() throws IOException { throw unsupported(); }
    public double readDouble() throws IOException { throw unsupported(); }
    public boolean readBoolean() throws IOException { throw unsupported(); }
    public byte readByte() throws IOException { throw unsupported(); }
    public short readShort() throws IOException { throw unsupported(); }
    public char readChar() throws IOException { throw unsupported(); }

    protected Class<?> resolveClass(ObjectStreamClass desc) throws IOException, ClassNotFoundException {
        return Class.forName(desc.getName());
    }
}
