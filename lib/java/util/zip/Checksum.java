package java.util.zip;

// A checksum of a byte stream (java.util.zip.Checksum).
/**
 * Interface for computing a checksum over data.
 */
public interface Checksum {
    void update(int b);

    void update(byte[] b, int off, int len);

    default void update(byte[] b) {
        update(b, 0, b.length);
    }

    long getValue();

    void reset();
}
