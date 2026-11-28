package java.util.concurrent;

import java.util.AbstractQueue;
import java.util.Iterator;
import java.util.LinkedList;

// An optionally bounded queue whose take waits for an element (java.util.concurrent.LinkedBlockingQueue). The VM
// runs the Java threads one at a time: waiting is done with the queue's monitor.
/**
 * A thread-safe queue backed by linked nodes, optionally bounded.
 */
public class LinkedBlockingQueue<E> extends AbstractQueue<E> implements BlockingQueue<E> {
    private final LinkedList<E> items = new LinkedList<E>();
    private final int capacity;

    public LinkedBlockingQueue() {
        this(Integer.MAX_VALUE);
    }

    public LinkedBlockingQueue(int capacity) {
        if (capacity <= 0) throw new IllegalArgumentException();
        this.capacity = capacity;
    }

    public synchronized boolean offer(E e) {
        if (e == null) throw new NullPointerException();
        if (items.size() >= capacity) return false;
        items.add(e);
        notifyAll();
        return true;
    }

    public synchronized void put(E e) throws InterruptedException {
        if (e == null) throw new NullPointerException();
        while (items.size() >= capacity) wait();
        items.add(e);
        notifyAll();
    }

    public synchronized boolean offer(E e, long timeout, TimeUnit unit) throws InterruptedException {
        long deadline = System.currentTimeMillis() + unit.toMillis(timeout);
        while (items.size() >= capacity) {
            long left = deadline - System.currentTimeMillis();
            if (left <= 0) return false;
            wait(left);
        }
        items.add(e);
        notifyAll();
        return true;
    }

    public synchronized E take() throws InterruptedException {
        while (items.isEmpty()) wait();
        E e = items.removeFirst();
        notifyAll();
        return e;
    }

    public synchronized E poll(long timeout, TimeUnit unit) throws InterruptedException {
        long deadline = System.currentTimeMillis() + unit.toMillis(timeout);
        while (items.isEmpty()) {
            long left = deadline - System.currentTimeMillis();
            if (left <= 0) return null;
            wait(left);
        }
        E e = items.removeFirst();
        notifyAll();
        return e;
    }

    public synchronized E poll() {
        if (items.isEmpty()) return null;
        E e = items.removeFirst();
        notifyAll();
        return e;
    }

    public synchronized E peek() {
        return items.isEmpty() ? null : items.getFirst();
    }

    public synchronized int size() {
        return items.size();
    }

    public synchronized int remainingCapacity() {
        return capacity - items.size();
    }

    public synchronized int drainTo(java.util.Collection<? super E> c) {
        return drainTo(c, Integer.MAX_VALUE);
    }

    public synchronized int drainTo(java.util.Collection<? super E> c, int maxElements) {
        int n = 0;
        while (n < maxElements && !items.isEmpty()) {
            c.add(items.removeFirst());
            n++;
        }
        if (n > 0) notifyAll();
        return n;
    }

    public synchronized Iterator<E> iterator() {
        return new LinkedList<E>(items).iterator();
    }
}
