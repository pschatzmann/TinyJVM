package java.util.concurrent.atomic;

import java.lang.reflect.Field;

// Atomic updates of a volatile int field (java.util.concurrent.atomic.AtomicIntegerFieldUpdater). The field
// is accessed by reflection; each update holds the monitor of the updater (see AtomicReferenceFieldUpdater).
/**
 * Atomic updates of an int field of an existing object.
 */
public abstract class AtomicIntegerFieldUpdater<T> {
    protected AtomicIntegerFieldUpdater() {
    }

    public static <U> AtomicIntegerFieldUpdater<U> newUpdater(Class<U> tclass, String fieldName) {
        return new ReflectiveUpdater<U>(tclass, fieldName);
    }

    public abstract boolean compareAndSet(T obj, int expect, int update);

    public abstract boolean weakCompareAndSet(T obj, int expect, int update);

    public abstract void set(T obj, int newValue);

    public abstract void lazySet(T obj, int newValue);

    public abstract int get(T obj);

    public abstract int getAndSet(T obj, int newValue);

    public abstract int getAndIncrement(T obj);

    public abstract int incrementAndGet(T obj);

    public abstract int addAndGet(T obj, int delta);

    public abstract int getAndAdd(T obj, int delta);

    private static final class ReflectiveUpdater<T> extends AtomicIntegerFieldUpdater<T> {
        private final Field field;

        ReflectiveUpdater(Class<T> tclass, String fieldName) {
            try {
                field = tclass.getDeclaredField(fieldName);
                field.setAccessible(true);
            } catch (NoSuchFieldException e) {
                throw new RuntimeException(e);
            }
        }

        private int read(T obj) {
            try {
                return ((Integer) field.get(obj)).intValue();
            } catch (IllegalAccessException e) {
                throw new RuntimeException(e);
            }
        }

        private void write(T obj, int value) {
            try {
                field.set(obj, Integer.valueOf(value));
            } catch (IllegalAccessException e) {
                throw new RuntimeException(e);
            }
        }

        public synchronized boolean compareAndSet(T obj, int expect, int update) {
            if (read(obj) != expect) return false;
            write(obj, update);
            return true;
        }

        public boolean weakCompareAndSet(T obj, int expect, int update) {
            return compareAndSet(obj, expect, update);
        }

        public synchronized void set(T obj, int newValue) {
            write(obj, newValue);
        }

        public void lazySet(T obj, int newValue) {
            set(obj, newValue);
        }

        public synchronized int get(T obj) {
            return read(obj);
        }

        public synchronized int getAndSet(T obj, int newValue) {
            int old = read(obj);
            write(obj, newValue);
            return old;
        }

        public synchronized int getAndIncrement(T obj) {
            return getAndAdd(obj, 1);
        }

        public synchronized int incrementAndGet(T obj) {
            return addAndGet(obj, 1);
        }

        public synchronized int addAndGet(T obj, int delta) {
            int next = read(obj) + delta;
            write(obj, next);
            return next;
        }

        public synchronized int getAndAdd(T obj, int delta) {
            int old = read(obj);
            write(obj, old + delta);
            return old;
        }
    }
}
