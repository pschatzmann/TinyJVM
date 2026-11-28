package java.util.stream;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.Spliterator;
import java.util.Spliterators;
import java.util.function.BinaryOperator;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;

// The Stream implementation. Elements are pulled one at a time through an iterator,
// so a pipeline over an infinite source works as long as a short-circuiting operation
// (limit, findFirst, anyMatch, ...) ends it. sorted() and the source of a stream made
// from a list are the only places where elements are held at once.
final class PipelineStream<T> implements Stream<T> {
    private final Iterator<T> source;
    private final ArrayList<Runnable> closeHandlers;

    PipelineStream(Iterator<T> source) {
        this(source, new ArrayList<Runnable>());
    }

    private PipelineStream(Iterator<T> source, ArrayList<Runnable> closeHandlers) {
        this.source = source;
        this.closeHandlers = closeHandlers;
    }

    // An iterator that computes each element when it is asked for, so that a stage
    // never reads ahead of the elements its consumer takes.
    abstract static class Lookahead<E> implements Iterator<E> {
        private E value;
        private boolean ready;
        private boolean done;

        // Stores the next element with put() and returns true, or returns false at the end.
        protected abstract boolean advance();

        protected final void put(E e) {
            value = e;
            ready = true;
        }

        public boolean hasNext() {
            if (ready) return true;
            if (done) return false;
            if (advance()) return true;
            done = true;
            return false;
        }

        public E next() {
            if (!hasNext()) throw new NoSuchElementException();
            ready = false;
            E e = value;
            value = null;
            return e;
        }
    }

    static <T> Stream<T> of(T t) {
        ArrayList<T> list = new ArrayList<T>();
        list.add(t);
        return new PipelineStream<T>(list.iterator());
    }

    static <T> Stream<T> of() {
        return new PipelineStream<T>(new ArrayList<T>().iterator());
    }

    static <T> Stream<T> fromArray(T[] values) {
        ArrayList<T> list = new ArrayList<T>(values.length);
        for (T v : values) list.add(v);
        return new PipelineStream<T>(list.iterator());
    }

    static <T> Stream<T> fromIterator(Iterator<T> it) {
        return new PipelineStream<T>(it);
    }

    private Iterator<T> src() {
        return source;
    }

    private <R> Stream<R> then(Iterator<R> next) {
        return new PipelineStream<R>(next, closeHandlers);
    }

    public Stream<T> filter(final Predicate<? super T> predicate) {
        final Iterator<T> in = src();
        return then(new Lookahead<T>() {
            protected boolean advance() {
                while (in.hasNext()) {
                    T t = in.next();
                    if (predicate.test(t)) {
                        put(t);
                        return true;
                    }
                }
                return false;
            }
        });
    }

    public <R> Stream<R> map(final Function<? super T, ? extends R> mapper) {
        final Iterator<T> in = src();
        return then(new Lookahead<R>() {
            protected boolean advance() {
                if (!in.hasNext()) return false;
                put(mapper.apply(in.next()));
                return true;
            }
        });
    }

    public Stream<T> distinct() {
        final Iterator<T> in = src();
        final HashSet<T> seen = new HashSet<T>();
        return then(new Lookahead<T>() {
            protected boolean advance() {
                while (in.hasNext()) {
                    T t = in.next();
                    if (seen.add(t)) {
                        put(t);
                        return true;
                    }
                }
                return false;
            }
        });
    }

    // A barrier: all the elements are read before the first one is passed on.
    public Stream<T> sorted() {
        return sorted(null);
    }

    public Stream<T> sorted(final Comparator<? super T> comparator) {
        final Iterator<T> in = src();
        return then(new Lookahead<T>() {
            private Iterator<T> sortedIt;

            protected boolean advance() {
                if (sortedIt == null) {
                    ArrayList<T> all = new ArrayList<T>();
                    while (in.hasNext()) all.add(in.next());
                    if (comparator == null) {
                        Collections.sort((List) all);
                    } else {
                        Collections.sort(all, comparator);
                    }
                    sortedIt = all.iterator();
                }
                if (!sortedIt.hasNext()) return false;
                put(sortedIt.next());
                return true;
            }
        });
    }

    public Stream<T> peek(final Consumer<? super T> action) {
        final Iterator<T> in = src();
        return then(new Lookahead<T>() {
            protected boolean advance() {
                if (!in.hasNext()) return false;
                T t = in.next();
                action.accept(t);
                put(t);
                return true;
            }
        });
    }

    public Stream<T> limit(final long maxSize) {
        if (maxSize < 0) throw new IllegalArgumentException(Long.toString(maxSize));
        final Iterator<T> in = src();
        return then(new Lookahead<T>() {
            private long taken;

            protected boolean advance() {
                // The source is not asked for an element once the limit is reached.
                if (taken >= maxSize || !in.hasNext()) return false;
                taken++;
                put(in.next());
                return true;
            }
        });
    }

    public Stream<T> skip(final long n) {
        if (n < 0) throw new IllegalArgumentException(Long.toString(n));
        final Iterator<T> in = src();
        return then(new Lookahead<T>() {
            private boolean skipped;

            protected boolean advance() {
                if (!skipped) {
                    skipped = true;
                    for (long i = 0; i < n && in.hasNext(); i++) in.next();
                }
                if (!in.hasNext()) return false;
                put(in.next());
                return true;
            }
        });
    }

    public void forEach(Consumer<? super T> action) {
        while (source.hasNext()) action.accept(source.next());
    }

    public void forEachOrdered(Consumer<? super T> action) {
        forEach(action);
    }

    public <R, A> R collect(Collector<? super T, A, R> collector) {
        A container = collector.supplier().get();
        while (source.hasNext()) collector.accumulator().accept(container, source.next());
        return collector.finisher().apply(container);
    }

    public T reduce(T identity, BinaryOperator<T> accumulator) {
        T result = identity;
        while (source.hasNext()) result = accumulator.apply(result, source.next());
        return result;
    }

    public Optional<T> reduce(BinaryOperator<T> accumulator) {
        if (!source.hasNext()) return Optional.empty();
        T result = source.next();
        while (source.hasNext()) result = accumulator.apply(result, source.next());
        return Optional.of(result);
    }

    public long count() {
        long n = 0;
        while (source.hasNext()) {
            source.next();
            n++;
        }
        return n;
    }

    public boolean anyMatch(Predicate<? super T> predicate) {
        while (source.hasNext()) {
            if (predicate.test(source.next())) return true;
        }
        return false;
    }

    public boolean allMatch(Predicate<? super T> predicate) {
        while (source.hasNext()) {
            if (!predicate.test(source.next())) return false;
        }
        return true;
    }

    public boolean noneMatch(Predicate<? super T> predicate) {
        return !anyMatch(predicate);
    }

    public Optional<T> findFirst() {
        return source.hasNext() ? Optional.of(source.next()) : Optional.<T>empty();
    }

    public Optional<T> findAny() {
        return findFirst();
    }

    public Object[] toArray() {
        ArrayList<T> all = new ArrayList<T>();
        while (source.hasNext()) all.add(source.next());
        return all.toArray();
    }

    public Iterator<T> iterator() {
        return source;
    }

    public Spliterator<T> spliterator() {
        return Spliterators.spliteratorUnknownSize(source, 0);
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
