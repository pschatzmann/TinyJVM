package java.lang.ref;

// Reference objects. TinyJVM has no weak or soft reference processing: the
// referent is held strongly and is never cleared by the collector. Code that
// depends on references being cleared under memory pressure will see the
// referent stay reachable.
/**
 * Abstract base of the reference classes (weak, soft and phantom references).
 */
public abstract class Reference<T> {
    private T referent;

    Reference(T referent) {
        this.referent = referent;
    }

    public T get() {
        return referent;
    }

    public void clear() {
        referent = null;
    }

    public boolean enqueue() {
        return false;
    }

    public boolean isEnqueued() {
        return false;
    }
}
