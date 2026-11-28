package java.util.concurrent;

import java.util.Queue;

// A queue whose operations can wait (java.util.concurrent.BlockingQueue).
/**
 * A queue whose operations wait until they can complete.
 */
public interface BlockingQueue<E> extends Queue<E> {
    void put(E e) throws InterruptedException;

    boolean offer(E e, long timeout, TimeUnit unit) throws InterruptedException;

    E take() throws InterruptedException;

    E poll(long timeout, TimeUnit unit) throws InterruptedException;

    int remainingCapacity();

    int drainTo(java.util.Collection<? super E> c);

    int drainTo(java.util.Collection<? super E> c, int maxElements);
}
