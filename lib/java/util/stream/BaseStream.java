package java.util.stream;

import java.util.Iterator;
import java.util.Spliterator;

// The base of Stream (java.util.stream.BaseStream). The TinyJVM streams are sequential and pull their elements one at a time, so
// parallel() and unordered() return the stream itself.
/**
 * Common base of the stream types.
 */
public interface BaseStream<T, S extends BaseStream<T, S>> extends AutoCloseable {
    Iterator<T> iterator();

    Spliterator<T> spliterator();

    boolean isParallel();

    S sequential();

    S parallel();

    S unordered();

    S onClose(Runnable closeHandler);

    void close();
}
