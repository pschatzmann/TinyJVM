package java.util.stream;

import java.util.Collections;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.BinaryOperator;
import java.util.function.Function;
import java.util.function.Supplier;

// A reduction of a stream into one result (java.util.stream.Collector).
/**
 * Describes how to collect the elements of a stream into a result.
 */
public interface Collector<T, A, R> {
    Supplier<A> supplier();

    BiConsumer<A, T> accumulator();

    BinaryOperator<A> combiner();

    Function<A, R> finisher();

    Set<Characteristics> characteristics();

    public static <T, R> Collector<T, R, R> of(final Supplier<R> supplier,
            final BiConsumer<R, T> accumulator, final BinaryOperator<R> combiner,
            final Characteristics... characteristics) {
        return of(supplier, accumulator, combiner, new Function<R, R>() {
            public R apply(R r) { return r; }
        }, characteristics);
    }

    public static <T, A, R> Collector<T, A, R> of(final Supplier<A> supplier,
            final BiConsumer<A, T> accumulator, final BinaryOperator<A> combiner,
            final Function<A, R> finisher, final Characteristics... characteristics) {
        final Set<Characteristics> set = characteristics.length == 0
                ? Collections.<Characteristics>emptySet()
                : new java.util.HashSet<Characteristics>(java.util.Arrays.asList(characteristics));
        return new Collector<T, A, R>() {
            public Supplier<A> supplier() { return supplier; }
            public BiConsumer<A, T> accumulator() { return accumulator; }
            public BinaryOperator<A> combiner() { return combiner; }
            public Function<A, R> finisher() { return finisher; }
            public Set<Characteristics> characteristics() { return set; }
        };
    }

    enum Characteristics { CONCURRENT, UNORDERED, IDENTITY_FINISH }
}
