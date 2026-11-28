package java.util.concurrent;

import java.util.AbstractQueue;
import java.util.Iterator;
import java.util.LinkedList;

// A queue with a fixed capacity (java.util.concurrent.ArrayBlockingQueue). The VM runs the Java threads one at a
// time, so the operations are atomic without locks; offer fails when the queue is full.
/**
 * A bounded, thread-safe queue backed by an array.
 */
public class ArrayBlockingQueue<E> extends AbstractQueue<E> {
    private final LinkedList<E> items = new LinkedList<E>();
    private final int capacity;

    public ArrayBlockingQueue(int capacity) {
        if (capacity <= 0) throw new IllegalArgumentException();
        this.capacity = capacity;
    }

    public boolean offer(E e) {
        if (e == null) throw new NullPointerException();
        if (items.size() >= capacity) return false;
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

    public int remainingCapacity() {
        return capacity - items.size();
    }

    public Iterator<E> iterator() {
        return items.iterator();
    }
}
