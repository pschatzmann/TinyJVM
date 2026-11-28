package java.util.concurrent.atomic;

import java.util.function.LongBinaryOperator; 
import java.util.function.LongUnaryOperator;

// Single-threaded: the VM runs one thread, so plain fields have the atomic semantics.
/**
 * A long value that can be updated atomically.
 */
public class AtomicLong extends Number {
    private long value;

    public AtomicLong() {
    }

    public AtomicLong(long initialValue) {
        value = initialValue;
    }

    public final long get() { return value; }

    public final void set(long newValue) { value = newValue; }

    public final void lazySet(long newValue) { value = newValue; }

    public final long getAndSet(long newValue) {
        long old = value;
        value = newValue;
        return old;
    }

    public final boolean compareAndSet(long expect, long update) {
        if (value != expect) return false;
        value = update;
        return true;
    }

    public final long getAndIncrement() { return value++; }

    public final long getAndDecrement() { return value--; }

    public final long getAndAdd(long delta) {
        long old = value;
        value += delta;
        return old;
    }

    public final long incrementAndGet() { return ++value; }

    public final long decrementAndGet() { return --value; }

    public final long addAndGet(long delta) {
        value += delta;
        return value;
    }

    public final long getAndUpdate(LongUnaryOperator f) {
        long old = value;
        value = f.applyAsLong(old);
        return old;
    }

    public final long updateAndGet(LongUnaryOperator f) {
        value = f.applyAsLong(value);
        return value;
    }

    public final long getAndAccumulate(long x, LongBinaryOperator f) {
        long old = value;
        value = f.applyAsLong(old, x);
        return old;
    }

    public final long accumulateAndGet(long x, LongBinaryOperator f) {
        value = f.applyAsLong(value, x);
        return value;
    }

    public int intValue() { return (int) value; }

    public long longValue() { return value; }

    public float floatValue() { return (float) value; }

    public double doubleValue() { return (double) value; }

    public String toString() { return Long.toString(value); }
}
