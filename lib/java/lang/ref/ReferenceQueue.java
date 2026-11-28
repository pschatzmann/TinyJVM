package java.lang.ref;

// Never receives entries: references are not cleared by the VM. remove() waits as the JDK does, so a
// thread that waits on the queue blocks until it is interrupted.
/**
 * A queue on which the garbage collector places references whose referents it has cleared.
 */
public class ReferenceQueue<T> {
    public ReferenceQueue() {
    }

    public Reference<? extends T> poll() {
        return null;
    }

    public Reference<? extends T> remove(long timeout) throws InterruptedException {
        if (timeout < 0) throw new IllegalArgumentException("Negative timeout value");
        if (timeout == 0) return remove();
        Thread.sleep(timeout);
        return null;
    }

    public Reference<? extends T> remove() throws InterruptedException {
        for (;;) {
            Thread.sleep(1000L);
        }
    }
}
