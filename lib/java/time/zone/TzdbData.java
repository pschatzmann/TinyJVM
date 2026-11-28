package java.time.zone;

// The IANA time-zone database (ThreeTen's TZDB.dat). The VM provides the bytes
// from a table in flash (src/tinyjvm/classlib/TzdbData.h), read in place, so
// the database never has to be copied into the Java heap.
final class TzdbData {
    private TzdbData() {}

    static native int size();

    // Reads up to len bytes at position pos; returns the count, or -1 at the end.
    static native int read(int pos, byte[] buffer, int offset, int len);
}
