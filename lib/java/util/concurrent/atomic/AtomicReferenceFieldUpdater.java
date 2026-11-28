package java.util.concurrent.atomic;

import java.lang.reflect.Field;

// Atomic updates of a volatile reference field (java.util.concurrent.atomic.AtomicReferenceFieldUpdater).
// The field is accessed by reflection. The VM runs the Java threads one at a time, and each update holds
// the monitor of the updater, so the compare and the set cannot interleave with another update.
/**
 * Atomic updates of an object reference field of an existing object.
 */
public abstract class AtomicReferenceFieldUpdater<T, V> {
    protected AtomicReferenceFieldUpdater() {
    }

    public static <U, W> AtomicReferenceFieldUpdater<U, W> newUpdater(Class<U> tclass, Class<W> vclass,
            String fieldName) {
        return new ReflectiveUpdater<U, W>(tclass, fieldName);
    }

    public abstract boolean compareAndSet(T obj, V expect, V update);

    public abstract boolean weakCompareAndSet(T obj, V expect, V update);

    public abstract void set(T obj, V newValue);

    public abstract void lazySet(T obj, V newValue);

    public abstract V get(T obj);

    public abstract V getAndSet(T obj, V newValue);

    private static final class ReflectiveUpdater<T, V> extends AtomicReferenceFieldUpdater<T, V> {
        private final Field field;

        ReflectiveUpdater(Class<T> tclass, String fieldName) {
            try {
                field = tclass.getDeclaredField(fieldName);
                field.setAccessible(true);
            } catch (NoSuchFieldException e) {
                throw new RuntimeException(e);
            }
        }

        @SuppressWarnings("unchecked")
        private V read(T obj) {
            try {
                return (V) field.get(obj);
            } catch (IllegalAccessException e) {
                throw new RuntimeException(e);
            }
        }

        private void write(T obj, V value) {
            try {
                field.set(obj, value);
            } catch (IllegalAccessException e) {
                throw new RuntimeException(e);
            }
        }

        public synchronized boolean compareAndSet(T obj, V expect, V update) {
            if (read(obj) != expect) return false;
            write(obj, update);
            return true;
        }

        public boolean weakCompareAndSet(T obj, V expect, V update) {
            return compareAndSet(obj, expect, update);
        }

        public synchronized void set(T obj, V newValue) {
            write(obj, newValue);
        }

        public void lazySet(T obj, V newValue) {
            set(obj, newValue);
        }

        public synchronized V get(T obj) {
            return read(obj);
        }

        public synchronized V getAndSet(T obj, V newValue) {
            V old = read(obj);
            write(obj, newValue);
            return old;
        }
    }
}
