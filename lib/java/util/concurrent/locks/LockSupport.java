package java.util.concurrent.locks;

// Blocks the current thread until it is unparked (java.util.concurrent.locks.LockSupport). The VM has no
// native park: a park takes the thread's permit if it was granted by unpark, and otherwise sleeps for a
// short time, so the thread gives the others a turn. Callers loop and check their condition after a park,
// as the JDK's own do.
/**
 * Basic methods to park and unpark threads.
 */
public class LockSupport {
    private static final long POLL_NANOS = 1000000L;

    private LockSupport() {
    }

    public static void park() {
        park0(POLL_NANOS);
    }

    public static void park(Object blocker) {
        park0(POLL_NANOS);
    }

    public static void parkNanos(long nanos) {
        park0(nanos);
    }

    public static void parkNanos(Object blocker, long nanos) {
        park0(nanos);
    }

    public static void unpark(Thread thread) {
        if (thread != null) {
            java.lang.ThreadPermit.grant(thread);
        }
    }

    private static void park0(long nanos) {
        if (java.lang.ThreadPermit.take(Thread.currentThread())) {
            return;
        }
        pause(nanos);
    }

    private static void pause(long nanos) {
        if (nanos <= 0) return;
        try {
            Thread.sleep(Math.max(1L, nanos / 1000000L));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
