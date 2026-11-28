package java.time.zone;

import java.io.InputStream;

// A stream over the embedded TZDB.dat.
final class TzdbInputStream extends InputStream {
    private int pos;

    TzdbInputStream() {}

    public int read() {
        byte[] one = new byte[1];
        int n = TzdbData.read(pos, one, 0, 1);
        if (n < 0) return -1;
        pos++;
        return one[0] & 0xFF;
    }

    public int read(byte[] b, int off, int len) {
        if (len == 0) return 0;
        int n = TzdbData.read(pos, b, off, len);
        if (n > 0) pos += n;
        return n;
    }

    // Current position in the database (used to reference rule blobs).
    int position() {
        return pos;
    }

    public long skip(long n) {
        long remaining = Math.min(n, TzdbData.size() - pos);
        pos += (int) remaining;
        return remaining;
    }

    public int available() {
        return TzdbData.size() - pos;
    }
}
