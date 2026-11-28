package java.util.concurrent.atomic;

// A reference holder. TinyJVM runs one thread at a time, so compare-and-set
// is a plain comparison.
/**
 * An object reference that can be updated atomically.
 */
public class AtomicReference<V> {
    public void lazySet(V newValue) {
        set(newValue);
    }

    private V value;

    public AtomicReference() {}

    public AtomicReference(V initialValue) {
        value = initialValue;
    }

    public final V get() { return value; }

    public final void set(V newValue) { value = newValue; }

    public final V getAndSet(V newValue) {
        V old = value;
        value = newValue;
        return old;
    }

    public final boolean compareAndSet(V expect, V update) {
        if (value != expect) return false;
        value = update;
        return true;
    }

    public String toString() {
        return String.valueOf(value);
    }
}
