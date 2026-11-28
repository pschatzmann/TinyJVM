package java.util.concurrent;

import java.util.AbstractQueue;
import java.util.Iterator;
import java.util.LinkedList;

// An unbounded queue (java.util.concurrent.ConcurrentLinkedQueue). The VM runs the Java threads one at a
// time, so the operations are atomic without locks.
/**
 * An unbounded, thread-safe queue that does not block.
 */
public class ConcurrentLinkedQueue<E> extends AbstractQueue<E> {
    private final LinkedList<E> items = new LinkedList<E>();

    public ConcurrentLinkedQueue() {
    }

    public boolean offer(E e) {
        if (e == null) throw new NullPointerException();
        return items.add(e);
    }

    public E poll() {
        return items.isEmpty() ? null : items.removeFirst();
    }

    public E peek() {
        return items.isEmpty() ? null : items.getFirst();
    }

    public int size() {
        return items.size();
    }

    public boolean isEmpty() {
        return items.isEmpty();
    }

    public Iterator<E> iterator() {
        return items.iterator();
    }
}
