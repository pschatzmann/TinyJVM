package java.util.concurrent.atomic;

// Single-threaded: the VM runs one thread, so plain array elements have the atomic semantics.
/**
 * A long array whose elements can be read and updated atomically.
 */
public class AtomicLongArray {
    private final long[] array;

    public AtomicLongArray(int length) {
        array = new long[length];
    }

    public AtomicLongArray(long[] source) {
        array = source.clone();
    }

    public final int length() { return array.length; }

    public final long get(int i) { return array[i]; }

    public final void set(int i, long newValue) { array[i] = newValue; }

    public final void lazySet(int i, long newValue) { array[i] = newValue; }

    public final long getAndSet(int i, long newValue) {
        long old = array[i];
        array[i] = newValue;
        return old;
    }

    public final boolean compareAndSet(int i, long expect, long update) {
        if (array[i] != expect) return false;
        array[i] = update;
        return true;
    }

    public final long getAndIncrement(int i) { return array[i]++; }

    public final long getAndDecrement(int i) { return array[i]--; }

    public final long getAndAdd(int i, long delta) {
        long old = array[i];
        array[i] += delta;
        return old;
    }

    public final long incrementAndGet(int i) { return ++array[i]; }

    public final long decrementAndGet(int i) { return --array[i]; }

    public final long addAndGet(int i, long delta) {
        array[i] += delta;
        return array[i];
    }

    public String toString() {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < array.length; i++) {
            if (i > 0) sb.append(", ");
            sb.append(array[i]);
        }
        return sb.append("]").toString();
    }
}
