package java.lang;

// The park permit of a thread (used by java.util.concurrent.locks.LockSupport): unpark grants it, and park
// takes it. A permit granted before the park is kept, so the wake-up is not lost.
/**
 * Internal permit that lets a thread run a task that was granted to it by the VM.
 */
public final class ThreadPermit {
    private static final java.util.Map<Thread, Boolean> PERMITS = new java.util.WeakHashMap<Thread, Boolean>();

    private ThreadPermit() {
    }

    public static synchronized void grant(Thread thread) {
        PERMITS.put(thread, Boolean.TRUE);
    }

    // True when the permit was granted (and is now taken).
    public static synchronized boolean take(Thread thread) {
        return PERMITS.remove(thread) != null;
    }
}
