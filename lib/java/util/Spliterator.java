package java.util;

import java.util.function.Consumer;

// Minimal Spliterator: sequential traversal only (no splitting or characteristics).
public interface Spliterator<T> {
    boolean tryAdvance(Consumer<? super T> action);

    default void forEachRemaining(Consumer<? super T> action) {
        while (tryAdvance(action)) {
        }
    }

    default long estimateSize() {
        return Long.MAX_VALUE;
    }
}
