package java.util.concurrent;

import java.util.HashMap;

// TinyJVM runs one thread at a time, so this is a HashMap with the ConcurrentMap
// interface. Like the JDK, it does not accept null keys or values.
/**
 * A thread-safe hash map.
 */
public class ConcurrentHashMap<K, V> extends HashMap<K, V> implements ConcurrentMap<K, V> {
    public ConcurrentHashMap() {}

    public ConcurrentHashMap(int initialCapacity) {}

    public ConcurrentHashMap(int initialCapacity, float loadFactor, int concurrencyLevel) {}

    public V put(K key, V value) {
        if (key == null || value == null) throw new NullPointerException();
        return super.put(key, value);
    }

    public V putIfAbsent(K key, V value) {
        V v = get(key);
        if (v == null) v = put(key, value);
        return v;
    }

    public boolean remove(Object key, Object value) {
        if (get(key) != null && get(key).equals(value)) {
            remove(key);
            return true;
        }
        return false;
    }

    public boolean replace(K key, V oldValue, V newValue) {
        if (get(key) != null && get(key).equals(oldValue)) {
            put(key, newValue);
            return true;
        }
        return false;
    }

    public V replace(K key, V value) {
        return containsKey(key) ? put(key, value) : null;
    }
}
