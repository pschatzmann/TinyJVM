package java.util.stream;

import java.util.Spliterator;
import java.util.function.Consumer;

/**
 * Creates streams from spliterators.
 */
public final class StreamSupport {
    private StreamSupport() {
    }

    // The elements are taken from the spliterator as the stream is read, so an unbounded spliterator works.
    public static <T> Stream<T> stream(final Spliterator<T> spliterator, boolean parallel) {
        return PipelineStream.fromIterator(new PipelineStream.Lookahead<T>() {
            protected boolean advance() {
                return spliterator.tryAdvance(new Consumer<T>() {
                    public void accept(T t) {
                        put(t);
                    }
                });
            }
        });
    }
}
