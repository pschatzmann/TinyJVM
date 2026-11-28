package java.util.concurrent.atomic;

/**
 * An array of object references that can be updated atomically.
 */
public class AtomicReferenceArray<E> {
    private final Object[] array;

    public AtomicReferenceArray(int length) {
        array = new Object[length];
    }

    public AtomicReferenceArray(E[] source) {
        array = new Object[source.length];
        System.arraycopy(source, 0, array, 0, source.length);
    }

    public final int length() { return array.length; }

    @SuppressWarnings("unchecked")
    public final E get(int i) { return (E) array[i]; }

    public final void set(int i, E newValue) { array[i] = newValue; }

    public final void lazySet(int i, E newValue) { array[i] = newValue; }

    @SuppressWarnings("unchecked")
    public final E getAndSet(int i, E newValue) {
        E old = (E) array[i];
        array[i] = newValue;
        return old;
    }

    public final E getAndUpdate(int i, java.util.function.UnaryOperator<E> updateFunction) {
        E prev = get(i);
        array[i] = updateFunction.apply(prev);
        return prev;
    }

    public final E updateAndGet(int i, java.util.function.UnaryOperator<E> updateFunction) {
        E next = updateFunction.apply(get(i));
        array[i] = next;
        return next;
    }

    public final boolean compareAndSet(int i, E expect, E update) {
        if (array[i] != expect) return false;
        array[i] = update;
        return true;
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
