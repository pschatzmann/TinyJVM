package java.time.zone;

// A rule blob inside the embedded TZDB.dat: read on first use, so that loading
// the database does not copy every rule into the heap.
final class TzdbRuleRef {
    private final int offset;
    private final int length;

    TzdbRuleRef(int offset, int length) {
        this.offset = offset;
        this.length = length;
    }

    byte[] read() {
        byte[] bytes = new byte[length];
        int done = 0;
        while (done < length) {
            int n = TzdbData.read(offset + done, bytes, done, length - done);
            if (n <= 0) throw new IllegalStateException("truncated TZDB data");
            done += n;
        }
        return bytes;
    }
}
