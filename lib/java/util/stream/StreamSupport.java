package java.util.stream;

import java.util.ArrayList;
import java.util.Spliterator;

// Creates streams from spliterators. The eager implementation drains the
// spliterator into a list up front.
/**
 * Creates streams from spliterators.
 */
public final class StreamSupport {
    private StreamSupport() {
    }

    public static <T> Stream<T> stream(Spliterator<T> spliterator, boolean parallel) {
        ArrayList<T> items = new ArrayList<T>();
        spliterator.forEachRemaining(items::add);
        return Stream.fromList(items);
    }
}
