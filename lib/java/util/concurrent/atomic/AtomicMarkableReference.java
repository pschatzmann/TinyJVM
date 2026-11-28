package java.util.concurrent.atomic;

// An object reference with a boolean mark, updated together (java.util.concurrent.atomic.AtomicMarkableReference).
// The operations are synchronized: the VM's threads run one at a time.
/**
 * An object reference with a boolean mark, updated atomically as a pair.
 */
public class AtomicMarkableReference<V> {
    private V reference;
    private boolean mark;

    public AtomicMarkableReference(V initialRef, boolean initialMark) {
        this.reference = initialRef;
        this.mark = initialMark;
    }

    public synchronized V getReference() {
        return reference;
    }

    public synchronized boolean isMarked() {
        return mark;
    }

    public synchronized V get(boolean[] markHolder) {
        markHolder[0] = mark;
        return reference;
    }

    public synchronized boolean weakCompareAndSet(V expectedReference, V newReference,
                                                  boolean expectedMark, boolean newMark) {
        return compareAndSet(expectedReference, newReference, expectedMark, newMark);
    }

    public synchronized boolean compareAndSet(V expectedReference, V newReference,
                                              boolean expectedMark, boolean newMark) {
        if (reference == expectedReference && mark == expectedMark) {
            reference = newReference;
            mark = newMark;
            return true;
        }
        return false;
    }

    public synchronized void set(V newReference, boolean newMark) {
        reference = newReference;
        mark = newMark;
    }

    public synchronized boolean attemptMark(V expectedReference, boolean newMark) {
        if (reference == expectedReference) {
            mark = newMark;
            return true;
        }
        return false;
    }
}
