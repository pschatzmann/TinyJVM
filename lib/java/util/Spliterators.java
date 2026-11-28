package java.util;

import java.util.function.Consumer;

// Spliterator factories over iterators and collections (sequential only).
/**
 * Static factory methods for spliterators.
 */
public final class Spliterators {
    private Spliterators() {
    }

    public static <T> Spliterator<T> spliteratorUnknownSize(Iterator<? extends T> iterator, int characteristics) {
        return new IteratorSpliterator<T>(iterator);
    }

    public static <T> Spliterator<T> spliterator(Iterator<? extends T> iterator, long size, int characteristics) {
        return new IteratorSpliterator<T>(iterator);
    }

    public static <T> Spliterator<T> spliterator(Collection<? extends T> c, int characteristics) {
        return new IteratorSpliterator<T>(c.iterator());
    }

    private static final class IteratorSpliterator<T> implements Spliterator<T> {
        private final Iterator<? extends T> it;

        IteratorSpliterator(Iterator<? extends T> it) {
            this.it = it;
        }

        public boolean tryAdvance(Consumer<? super T> action) {
            if (!it.hasNext()) return false;
            action.accept(it.next());
            return true;
        }
    }
}
