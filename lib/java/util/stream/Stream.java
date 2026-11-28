package java.util.stream;

import java.util.Comparator;
import java.util.Iterator;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.BinaryOperator;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;

// A sequence of elements (java.util.stream.Stream, Java 8 API subset).
// TinyJVM streams are lazy: elements are pulled through the pipeline one at a time, so
// infinite streams (Stream.iterate, Stream.generate) work with a short-circuiting operation.
/**
 * A sequence of elements with operations such as filter, map and collect.
 */
public interface Stream<T> extends BaseStream<T, Stream<T>> {
    Stream<T> filter(Predicate<? super T> predicate);

    <R> Stream<R> map(Function<? super T, ? extends R> mapper);

    Stream<T> distinct();

    Stream<T> sorted();

    Stream<T> sorted(Comparator<? super T> comparator);

    Stream<T> peek(Consumer<? super T> action);

    Stream<T> limit(long maxSize);

    Stream<T> skip(long n);

    void forEach(Consumer<? super T> action);

    void forEachOrdered(Consumer<? super T> action);

    <R, A> R collect(Collector<? super T, A, R> collector);

    T reduce(T identity, BinaryOperator<T> accumulator);

    Optional<T> reduce(BinaryOperator<T> accumulator);

    long count();

    boolean anyMatch(Predicate<? super T> predicate);

    boolean allMatch(Predicate<? super T> predicate);

    boolean noneMatch(Predicate<? super T> predicate);

    Optional<T> findFirst();

    Optional<T> findAny();

    Object[] toArray();

    Iterator<T> iterator();

    static <T> Stream<T> of(T t) {
        return PipelineStream.of(t);
    }

    @SafeVarargs
    static <T> Stream<T> of(T... values) {
        return PipelineStream.fromArray(values);
    }

    static <T> Stream<T> empty() {
        return PipelineStream.of();
    }

    // An infinite stream: seed, f(seed), f(f(seed)), ... The elements are computed when they are read.
    static <T> Stream<T> iterate(final T seed, final UnaryOperator<T> f) {
        return PipelineStream.fromIterator(new PipelineStream.Lookahead<T>() {
            private T current;
            private boolean started;

            protected boolean advance() {
                current = started ? f.apply(current) : seed;
                started = true;
                put(current);
                return true;
            }
        });
    }

    // The stream seed, f(seed), ... while hasNext holds; the stream ends at the first element that fails it.
    static <T> Stream<T> iterate(final T seed, final Predicate<? super T> hasNext, final UnaryOperator<T> next) {
        return PipelineStream.fromIterator(new PipelineStream.Lookahead<T>() {
            private T current;
            private boolean started;

            protected boolean advance() {
                current = started ? next.apply(current) : seed;
                started = true;
                if (!hasNext.test(current)) return false;
                put(current);
                return true;
            }
        });
    }

    // An infinite stream of values from the supplier, read when they are needed.
    static <T> Stream<T> generate(final Supplier<? extends T> s) {
        return PipelineStream.fromIterator(new PipelineStream.Lookahead<T>() {
            protected boolean advance() {
                put(s.get());
                return true;
            }
        });
    }

    // The elements of a, then those of b. Both streams are read as the result is read.
    static <T> Stream<T> concat(Stream<? extends T> a, Stream<? extends T> b) {
        final Iterator<? extends T> first = a.iterator();
        final Iterator<? extends T> second = b.iterator();
        return PipelineStream.fromIterator(new PipelineStream.Lookahead<T>() {
            protected boolean advance() {
                if (first.hasNext()) {
                    put(first.next());
                    return true;
                }
                if (second.hasNext()) {
                    put(second.next());
                    return true;
                }
                return false;
            }
        });
    }

    // Used by Collection.stream().
    static <T> Stream<T> fromList(java.util.List<T> items) {
        return PipelineStream.fromIterator(new java.util.ArrayList<T>(items).iterator());
    }
}
