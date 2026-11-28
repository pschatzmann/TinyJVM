package java.lang.ref;

/**
 * A reference that does not keep its referent alive. The collector clears it when the referent is no longer strongly reachable.
 */
public class WeakReference<T> extends Reference<T> {
    public WeakReference(T referent) {
        super(referent);
    }

    public WeakReference(T referent, ReferenceQueue<? super T> q) {
        super(referent);
    }
}
