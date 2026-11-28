package java.util.stream;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Spliterator;
import java.util.Spliterators;
import java.util.function.BinaryOperator;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;

// The eager Stream implementation: the elements are held in a list, and every
// operation returns a new stream over a new list.
final class ListStream<T> implements Stream<T> {
    private final ArrayList<T> items;
    private final ArrayList<Runnable> closeHandlers = new ArrayList<Runnable>();

    ListStream(ArrayList<T> items) {
        this.items = items;
    }

    static <T> Stream<T> of(T t) {
        ArrayList<T> list = new ArrayList<T>();
        list.add(t);
        return new ListStream<T>(list);
    }

    static <T> Stream<T> of() {
        return new ListStream<T>(new ArrayList<T>());
    }

    static <T> Stream<T> fromArray(T[] values) {
        ArrayList<T> list = new ArrayList<T>(values.length);
        for (T v : values) list.add(v);
        return new ListStream<T>(list);
    }

    public Stream<T> filter(Predicate<? super T> predicate) {
        ArrayList<T> out = new ArrayList<T>();
        for (T t : items) {
            if (predicate.test(t)) out.add(t);
        }
        return new ListStream<T>(out);
    }

    @SuppressWarnings("unchecked")
    public <R> Stream<R> map(Function<? super T, ? extends R> mapper) {
        ArrayList<R> out = new ArrayList<R>(items.size());
        for (T t : items) out.add(mapper.apply(t));
        return new ListStream<R>(out);
    }

    public Stream<T> distinct() {
        return new ListStream<T>(new ArrayList<T>(new LinkedHashSet<T>(items)));
    }

    public Stream<T> sorted() {
        ArrayList<T> out = new ArrayList<T>(items);
        Collections.sort((List) out);
        return new ListStream<T>(out);
    }

    public Stream<T> sorted(Comparator<? super T> comparator) {
        ArrayList<T> out = new ArrayList<T>(items);
        Collections.sort(out, comparator);
        return new ListStream<T>(out);
    }

    public Stream<T> peek(Consumer<? super T> action) {
        for (T t : items) action.accept(t);
        return this;
    }

    public Stream<T> limit(long maxSize) {
        if (maxSize < 0) throw new IllegalArgumentException(Long.toString(maxSize));
        int n = (int) Math.min(maxSize, items.size());
        return new ListStream<T>(new ArrayList<T>(items.subList(0, n)));
    }

    public Stream<T> skip(long n) {
        if (n < 0) throw new IllegalArgumentException(Long.toString(n));
        int from = (int) Math.min(n, items.size());
        return new ListStream<T>(new ArrayList<T>(items.subList(from, items.size())));
    }

    public void forEach(Consumer<? super T> action) {
        for (T t : items) action.accept(t);
    }

    public void forEachOrdered(Consumer<? super T> action) {
        forEach(action);
    }

    public <R, A> R collect(Collector<? super T, A, R> collector) {
        A container = collector.supplier().get();
        for (T t : items) collector.accumulator().accept(container, t);
        return collector.finisher().apply(container);
    }

    public T reduce(T identity, BinaryOperator<T> accumulator) {
        T result = identity;
        for (T t : items) result = accumulator.apply(result, t);
        return result;
    }

    public Optional<T> reduce(BinaryOperator<T> accumulator) {
        if (items.isEmpty()) return Optional.empty();
        T result = items.get(0);
        for (int i = 1; i < items.size(); i++) result = accumulator.apply(result, items.get(i));
        return Optional.of(result);
    }

    public long count() {
        return items.size();
    }

    public boolean anyMatch(Predicate<? super T> predicate) {
        for (T t : items) {
            if (predicate.test(t)) return true;
        }
        return false;
    }

    public boolean allMatch(Predicate<? super T> predicate) {
        for (T t : items) {
            if (!predicate.test(t)) return false;
        }
        return true;
    }

    public boolean noneMatch(Predicate<? super T> predicate) {
        return !anyMatch(predicate);
    }

    public Optional<T> findFirst() {
        return items.isEmpty() ? Optional.<T>empty() : Optional.of(items.get(0));
    }

    public Optional<T> findAny() {
        return findFirst();
    }

    public Object[] toArray() {
        return items.toArray();
    }

    public Iterator<T> iterator() {
        return items.iterator();
    }

    public Spliterator<T> spliterator() {
        return Spliterators.spliteratorUnknownSize(items.iterator(), 0);
    }

    public boolean isParallel() {
        return false;
    }

    public Stream<T> sequential() {
        return this;
    }

    public Stream<T> parallel() {
        return this;
    }

    public Stream<T> unordered() {
        return this;
    }

    public Stream<T> onClose(Runnable closeHandler) {
        closeHandlers.add(closeHandler);
        return this;
    }

    public void close() {
        for (Runnable r : closeHandlers) r.run();
        closeHandlers.clear();
    }
}
