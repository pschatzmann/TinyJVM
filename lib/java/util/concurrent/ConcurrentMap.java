package java.util.concurrent;

import java.util.Map;

// The atomic operations (putIfAbsent, replace, remove(key, value)) are the default
// methods of Map; the VM runs one thread, so those defaults are atomic.
/**
 * A map with atomic operations for thread-safe use.
 */
public interface ConcurrentMap<K, V> extends Map<K, V> {
}
