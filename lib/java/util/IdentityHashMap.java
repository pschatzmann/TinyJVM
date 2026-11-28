package java.util;

// A map that compares keys by identity (java.util.IdentityHashMap). The entries are kept in insertion order and
// looked up by a linear search: the VM has no identity hash table.
/**
 * A map that compares keys by identity (==) instead of equals.
 */
public class IdentityHashMap<K, V> extends AbstractMap<K, V> {
    private final ArrayList<K> keys = new ArrayList<K>();
    private final ArrayList<V> values = new ArrayList<V>();

    public IdentityHashMap() {
    }

    public IdentityHashMap(int expectedMaxSize) {
    }

    private int indexOf(Object key) {
        for (int i = 0; i < keys.size(); i++) {
            if (keys.get(i) == key) return i;
        }
        return -1;
    }

    public int size() {
        return keys.size();
    }

    public V get(Object key) {
        int i = indexOf(key);
        return i < 0 ? null : values.get(i);
    }

    public boolean containsKey(Object key) {
        return indexOf(key) >= 0;
    }

    public V put(K key, V value) {
        int i = indexOf(key);
        if (i >= 0) return values.set(i, value);
        keys.add(key);
        values.add(value);
        return null;
    }

    public V remove(Object key) {
        int i = indexOf(key);
        if (i < 0) return null;
        keys.remove(i);
        return values.remove(i);
    }

    public void clear() {
        keys.clear();
        values.clear();
    }

    public Set<Map.Entry<K, V>> entrySet() {
        Set<Map.Entry<K, V>> entries = new LinkedHashSet<Map.Entry<K, V>>();
        for (int i = 0; i < keys.size(); i++) {
            entries.add(new AbstractMap.SimpleEntry<K, V>(keys.get(i), values.get(i)));
        }
        return entries;
    }
}
