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
// TinyJVM streams are eager: each operation runs to completion over an in-memory
// list, so infinite streams (Stream.iterate, Stream.generate) are not supported.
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
        return ListStream.of(t);
    }

    @SafeVarargs
    static <T> Stream<T> of(T... values) {
        return ListStream.fromArray(values);
    }

    static <T> Stream<T> empty() {
        return ListStream.of();
    }

    // The elements of a, then those of b (the streams are read at once: the library's streams are eager).
    static <T> Stream<T> concat(Stream<? extends T> a, Stream<? extends T> b) {
        java.util.ArrayList<T> items = new java.util.ArrayList<T>();
        for (java.util.Iterator<? extends T> it = a.iterator(); it.hasNext();) {
            items.add(it.next());
        }
        for (java.util.Iterator<? extends T> it = b.iterator(); it.hasNext();) {
            items.add(it.next());
        }
        return new ListStream<T>(items);
    }

    // Used by Collection.stream().
    static <T> Stream<T> fromList(java.util.List<T> items) {
        return new ListStream<T>(new java.util.ArrayList<T>(items));
    }
}
