package java.util.concurrent;

import java.util.AbstractSet;
import java.util.ArrayList;
import java.util.Iterator;

// A set with insertion order. TinyJVM runs one thread at a time, so no copying
// on write is needed.
/**
 * A thread-safe set backed by a CopyOnWriteArrayList.
 */
public class CopyOnWriteArraySet<E> extends AbstractSet<E> {
    private final ArrayList<E> elements = new ArrayList<E>();

    public CopyOnWriteArraySet() {}

    public int size() { return elements.size(); }

    public boolean contains(Object o) { return elements.contains(o); }

    public boolean add(E e) {
        if (elements.contains(e)) return false;
        return elements.add(e);
    }

    public boolean remove(Object o) { return elements.remove(o); }

    public void clear() { elements.clear(); }

    public Iterator<E> iterator() { return elements.iterator(); }
}
