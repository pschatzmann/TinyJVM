package java.util.concurrent.atomic;

// A long counter with add and sum (java.util.concurrent.atomic.LongAdder). The VM runs one thread at a time, so
// a plain field is atomic enough.
/**
 * A long counter that can be updated by many threads with little contention.
 */
public class LongAdder extends Number {
    private long value;

    public LongAdder() {
    }

    public void add(long x) {
        value += x;
    }

    public void increment() {
        value++;
    }

    public void decrement() {
        value--;
    }

    public long sum() {
        return value;
    }

    public void reset() {
        value = 0;
    }

    public long sumThenReset() {
        long v = value;
        value = 0;
        return v;
    }

    public int intValue() {
        return (int) value;
    }

    public long longValue() {
        return value;
    }

    public float floatValue() {
        return value;
    }

    public double doubleValue() {
        return value;
    }

    public String toString() {
        return Long.toString(value);
    }
}
