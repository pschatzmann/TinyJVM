package java.util.stream;

import java.util.function.IntPredicate;
import java.util.function.IntUnaryOperator;
import java.util.function.IntFunction;
import java.util.function.IntConsumer;

// A stream of int values (java.util.stream.IntStream), eager like the library's other streams: the values are
// kept in an array. String.chars() makes one of the characters.
/**
 * A sequence of int values, with operations that produce new streams.
 */
public interface IntStream {
    // The stream of the values of an array (used by String.chars and the factories below).
    static IntStream of(int... values) {
        return new IntArrayStream(values.clone());
    }

    static IntStream ofChars(char[] chars) {
        int[] values = new int[chars.length];
        for (int i = 0; i < chars.length; i++) values[i] = chars[i];
        return new IntArrayStream(values);
    }

    IntStream filter(IntPredicate predicate);

    IntStream map(IntUnaryOperator mapper);

    <U> Stream<U> mapToObj(IntFunction<? extends U> mapper);

    long count();

    int sum();

    boolean anyMatch(IntPredicate predicate);

    boolean allMatch(IntPredicate predicate);

    boolean noneMatch(IntPredicate predicate);

    void forEach(IntConsumer action);

    int[] toArray();
}

final class IntArrayStream implements IntStream {
    private final int[] values;

    IntArrayStream(int[] values) {
        this.values = values;
    }

    public IntStream filter(IntPredicate predicate) {
        int[] out = new int[values.length];
        int n = 0;
        for (int v : values) {
            if (predicate.test(v)) out[n++] = v;
        }
        return new IntArrayStream(java.util.Arrays.copyOf(out, n));
    }

    public IntStream map(IntUnaryOperator mapper) {
        int[] out = new int[values.length];
        for (int i = 0; i < values.length; i++) out[i] = mapper.applyAsInt(values[i]);
        return new IntArrayStream(out);
    }

    public <U> Stream<U> mapToObj(IntFunction<? extends U> mapper) {
        java.util.List<U> out = new java.util.ArrayList<U>();
        for (int v : values) out.add(mapper.apply(v));
        return out.stream();
    }

    public long count() {
        return values.length;
    }

    public int sum() {
        int s = 0;
        for (int v : values) s += v;
        return s;
    }

    public boolean anyMatch(IntPredicate predicate) {
        for (int v : values) {
            if (predicate.test(v)) return true;
        }
        return false;
    }

    public boolean allMatch(IntPredicate predicate) {
        for (int v : values) {
            if (!predicate.test(v)) return false;
        }
        return true;
    }

    public boolean noneMatch(IntPredicate predicate) {
        return !anyMatch(predicate);
    }

    public void forEach(IntConsumer action) {
        for (int v : values) action.accept(v);
    }

    public int[] toArray() {
        return values.clone();
    }
}
