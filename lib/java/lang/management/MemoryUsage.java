package java.lang.management;

// The memory usage of a memory pool or of the heap (java.lang.management.MemoryUsage).
/**
 * A snapshot of the usage of a memory area: initial, used, committed and maximum size.
 */
public class MemoryUsage {
    private final long init;
    private final long used;
    private final long committed;
    private final long max;

    public MemoryUsage(long init, long used, long committed, long max) {
        this.init = init;
        this.used = used;
        this.committed = committed;
        this.max = max;
    }

    public long getInit() { return init; }

    public long getUsed() { return used; }

    public long getCommitted() { return committed; }

    public long getMax() { return max; }

    public String toString() {
        return "init = " + init + "(" + (init >> 10) + "K) used = " + used + "(" + (used >> 10)
                + "K) committed = " + committed + "(" + (committed >> 10) + "K) max = " + max
                + "(" + (max >> 10) + "K)";
    }
}
