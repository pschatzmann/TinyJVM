package java.util;

// A map keyed by the constants of one enum class, stored by ordinal.
/**
 * A map whose keys are the constants of one enum type, stored in an array.
 */
public class EnumMap<K extends Enum<K>, V> extends AbstractMap<K, V> {
    private final Class<K> keyType;
    private final K[] universe;
    private final Object[] values;
    private final boolean[] present;
    private int size;

    public EnumMap(Class<K> keyType) {
        this.keyType = keyType;
        this.universe = EnumSet.constantsOf(keyType);
        this.values = new Object[universe.length];
        this.present = new boolean[universe.length];
    }

    private int indexOf(Object key) {
        if (!(key instanceof Enum)) return -1;
        Enum<?> e = (Enum<?>) key;
        int i = e.ordinal();
        return (i < universe.length && universe[i] == e) ? i : -1;
    }

    @SuppressWarnings("unchecked")
    public V put(K key, V value) {
        if (key == null) throw new NullPointerException();
        int i = indexOf(key);
        if (i < 0) throw new ClassCastException(key.getClass().getName());
        V old = present[i] ? (V) values[i] : null;
        if (!present[i]) {
            present[i] = true;
            size++;
        }
        values[i] = value;
        return old;
    }

    @SuppressWarnings("unchecked")
    public V get(Object key) {
        int i = indexOf(key);
        return (i >= 0 && present[i]) ? (V) values[i] : null;
    }

    public boolean containsKey(Object key) {
        int i = indexOf(key);
        return i >= 0 && present[i];
    }

    @SuppressWarnings("unchecked")
    public V remove(Object key) {
        int i = indexOf(key);
        if (i < 0 || !present[i]) return null;
        V old = (V) values[i];
        present[i] = false;
        values[i] = null;
        size--;
        return old;
    }

    public int size() {
        return size;
    }

    public void clear() {
        for (int i = 0; i < present.length; i++) {
            present[i] = false;
            values[i] = null;
        }
        size = 0;
    }

    public Set<Map.Entry<K, V>> entrySet() {
        return new AbstractSet<Map.Entry<K, V>>() {
            public int size() {
                return size;
            }

            public Iterator<Map.Entry<K, V>> iterator() {
                return new Iterator<Map.Entry<K, V>>() {
                    private int next = advance(0);
                    private int last = -1;

                    private int advance(int from) {
                        int i = from;
                        while (i < present.length && !present[i]) i++;
                        return i;
                    }

                    public boolean hasNext() {
                        return next < present.length;
                    }

                    @SuppressWarnings("unchecked")
                    public Map.Entry<K, V> next() {
                        if (next >= present.length) throw new NoSuchElementException();
                        last = next;
                        next = advance(next + 1);
                        final int i = last;
                        return new Map.Entry<K, V>() {
                            public K getKey() { return universe[i]; }

                            @SuppressWarnings("unchecked")
                            public V getValue() { return (V) values[i]; }

                            @SuppressWarnings("unchecked")
                            public V setValue(V value) {
                                V old = (V) values[i];
                                values[i] = value;
                                return old;
                            }
                        };
                    }

                    public void remove() {
                        if (last < 0) throw new IllegalStateException();
                        EnumMap.this.remove(universe[last]);
                        last = -1;
                    }
                };
            }
        };
    }
}
