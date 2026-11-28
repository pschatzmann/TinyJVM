package java.util.concurrent.atomic;

// Single-threaded: the VM runs one thread, so plain array elements have the atomic semantics.
/**
 * An int array whose elements can be read and updated atomically.
 */
public class AtomicIntegerArray {
    private final int[] array;

    public AtomicIntegerArray(int length) {
        array = new int[length];
    }

    public AtomicIntegerArray(int[] source) {
        array = source.clone();
    }

    public final int length() { return array.length; }

    public final int get(int i) { return array[i]; }

    public final void set(int i, int newValue) { array[i] = newValue; }

    public final void lazySet(int i, int newValue) { array[i] = newValue; }

    public final int getAndSet(int i, int newValue) {
        int old = array[i];
        array[i] = newValue;
        return old;
    }

    public final boolean compareAndSet(int i, int expect, int update) {
        if (array[i] != expect) return false;
        array[i] = update;
        return true;
    }

    public final int getAndIncrement(int i) { return array[i]++; }

    public final int getAndDecrement(int i) { return array[i]--; }

    public final int getAndAdd(int i, int delta) {
        int old = array[i];
        array[i] += delta;
        return old;
    }

    public final int incrementAndGet(int i) { return ++array[i]; }

    public final int decrementAndGet(int i) { return --array[i]; }

    public final int addAndGet(int i, int delta) {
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
