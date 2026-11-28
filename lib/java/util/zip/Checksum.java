package java.util.zip;

// A checksum of a byte stream (java.util.zip.Checksum).
public interface Checksum {
    void update(int b);

    void update(byte[] b, int off, int len);

    default void update(byte[] b) {
        update(b, 0, b.length);
    }

    long getValue();

    void reset();
}
