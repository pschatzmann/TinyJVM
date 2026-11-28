package java.lang.ref;

/**
 * A reference to an object that the collector may clear when memory is low.
 */
public class SoftReference<T> extends Reference<T> {
    public SoftReference(T referent) {
        super(referent);
    }

    public SoftReference(T referent, ReferenceQueue<? super T> q) {
        super(referent);
    }
}
