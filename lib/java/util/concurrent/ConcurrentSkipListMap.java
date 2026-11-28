package java.util.concurrent;

import java.util.Comparator;
import java.util.TreeMap;

// A sorted map. The VM runs one thread, so the TreeMap needs no synchronization.
/**
 * A thread-safe sorted map.
 */
public class ConcurrentSkipListMap<K, V> extends TreeMap<K, V> implements ConcurrentNavigableMap<K, V> {
    public ConcurrentSkipListMap() {
        super();
    }

    public ConcurrentSkipListMap(Comparator<? super K> comparator) {
        super(comparator);
    }
}
