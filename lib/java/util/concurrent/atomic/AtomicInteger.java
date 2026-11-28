package java.util.concurrent.atomic;

import java.util.function.IntBinaryOperator; 
import java.util.function.IntUnaryOperator;

// Single-threaded: the VM runs one thread, so plain fields have the atomic semantics.
/**
 * An int value that can be updated atomically.
 */
public class AtomicInteger extends Number {
    private int value;

    public AtomicInteger() {
    }

    public AtomicInteger(int initialValue) {
        value = initialValue;
    }

    public final int get() { return value; }

    public final void set(int newValue) { value = newValue; }

    public final void lazySet(int newValue) { value = newValue; }

    public final int getAndSet(int newValue) {
        int old = value;
        value = newValue;
        return old;
    }

    public final boolean compareAndSet(int expect, int update) {
        if (value != expect) return false;
        value = update;
        return true;
    }

    public final int getAndIncrement() { return value++; }

    public final int getAndDecrement() { return value--; }

    public final int getAndAdd(int delta) {
        int old = value;
        value += delta;
        return old;
    }

    public final int incrementAndGet() { return ++value; }

    public final int decrementAndGet() { return --value; }

    public final int addAndGet(int delta) {
        value += delta;
        return value;
    }

    public final int getAndUpdate(IntUnaryOperator f) {
        int old = value;
        value = f.applyAsInt(old);
        return old;
    }

    public final int updateAndGet(IntUnaryOperator f) {
        value = f.applyAsInt(value);
        return value;
    }

    public final int getAndAccumulate(int x, IntBinaryOperator f) {
        int old = value;
        value = f.applyAsInt(old, x);
        return old;
    }

    public final int accumulateAndGet(int x, IntBinaryOperator f) {
        value = f.applyAsInt(value, x);
        return value;
    }

    public int intValue() { return (int) value; }

    public long longValue() { return value; }

    public float floatValue() { return (float) value; }

    public double doubleValue() { return (double) value; }

    public String toString() { return Long.toString(value); }
}
