package java.util.concurrent;

import java.util.NavigableMap;

// The navigable operations are not provided (TreeMap is a SortedMap only).
/**
 * A concurrent sorted map with navigation methods.
 */
public interface ConcurrentNavigableMap<K, V> extends ConcurrentMap<K, V>, NavigableMap<K, V> {
}
