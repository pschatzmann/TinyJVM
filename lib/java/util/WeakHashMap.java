package java.util;

// TinyJVM has no weak references: entries are never removed by the collector.
// Otherwise this is a HashMap (java.util.WeakHashMap API).
public class WeakHashMap<K, V> extends HashMap<K, V> {
    public WeakHashMap() {}

    public WeakHashMap(int initialCapacity) {}

    public WeakHashMap(int initialCapacity, float loadFactor) {}
}
