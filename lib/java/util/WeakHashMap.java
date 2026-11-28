package java.util;

// TinyJVM has no weak references: entries are never removed by the collector.
// Otherwise this is a HashMap (java.util.WeakHashMap API).
/**
 * A hash map whose keys are held through weak references, so entries go away when their keys are no longer used.
 */
public class WeakHashMap<K, V> extends HashMap<K, V> {
    public WeakHashMap() {}

    public WeakHashMap(int initialCapacity) {}

    public WeakHashMap(int initialCapacity, float loadFactor) {}
}
