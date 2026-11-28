package java.lang.ref;

// A phantom reference: get() always returns null, as in the JDK. The referent is held by the
// Reference base class, so it is not collected early either; the queue is not filled (see Reference).
/**
 * A reference that is enqueued after its referent has been finalized or freed, used to clean up after objects.
 */
public class PhantomReference<T> extends Reference<T> {
    public PhantomReference(T referent, ReferenceQueue<? super T> q) {
        super(referent);
    }

    public T get() {
        return null;
    }
}
