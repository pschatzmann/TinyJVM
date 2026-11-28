package java.util.concurrent;

import java.util.LinkedList;

// An unbounded deque (java.util.concurrent.ConcurrentLinkedDeque). It is a LinkedList: the VM runs the Java
// threads one at a time, so the operations are atomic without locks, as in ConcurrentLinkedQueue.
public class ConcurrentLinkedDeque<E> extends LinkedList<E> {
    public ConcurrentLinkedDeque() {
    }
}
