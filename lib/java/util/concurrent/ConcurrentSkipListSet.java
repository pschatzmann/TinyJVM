package java.util.concurrent;

import java.util.AbstractSet;
import java.util.Collection;
import java.util.Comparator;
import java.util.Iterator;
import java.util.TreeSet;

// A sorted set that is safe for the VM's threads (java.util.concurrent.ConcurrentSkipListSet). It is a TreeSet
// underneath: the threads run one at a time, so each operation is atomic.
/**
 * A thread-safe sorted set.
 */
public class ConcurrentSkipListSet<E> extends AbstractSet<E> {
    private final TreeSet<E> items;

    public ConcurrentSkipListSet() {
        items = new TreeSet<E>();
    }

    public ConcurrentSkipListSet(Comparator<? super E> comparator) {
        items = new TreeSet<E>(comparator);
    }

    public ConcurrentSkipListSet(Collection<? extends E> c) {
        items = new TreeSet<E>();
        addAll(c);
    }

    public boolean add(E e) {
        if (e == null) throw new NullPointerException();
        return items.add(e);
    }

    public boolean contains(Object o) {
        return items.contains(o);
    }

    public boolean remove(Object o) {
        return items.remove(o);
    }

    public int size() {
        return items.size();
    }

    public E first() {
        return items.first();
    }

    public E last() {
        return items.last();
    }

    public Iterator<E> iterator() {
        return new TreeSet<E>(items).iterator();
    }
}
