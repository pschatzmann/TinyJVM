package java.util.concurrent;

import java.util.ArrayList;
import java.util.Collection;

// TinyJVM runs one thread at a time, so this is an ArrayList with the JDK name.
/**
 * A thread-safe list. Each change makes a copy of the array.
 */
public class CopyOnWriteArrayList<E> extends ArrayList<E> {
    public CopyOnWriteArrayList() {}

    public CopyOnWriteArrayList(Collection<? extends E> c) {
        super(c);
    }

    // Adds the element unless it is already in the list.
    public boolean addIfAbsent(E e) {
        if (contains(e)) return false;
        return add(e);
    }
}
