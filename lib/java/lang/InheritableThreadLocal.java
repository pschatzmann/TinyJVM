package java.lang;

// A thread-local value that child threads inherit (java.lang.InheritableThreadLocal). Threads do not inherit
// values here: it behaves as a ThreadLocal.
/**
 * A ThreadLocal whose value is inherited by threads that the current thread creates.
 */
public class InheritableThreadLocal<T> extends ThreadLocal<T> {
    public InheritableThreadLocal() {
    }
}
