package java.lang;

// A per-thread value. TinyJVM runs one thread at a time, so this holds one value.
/**
 * A variable with a separate value for each thread that accesses it.
 */
public class ThreadLocal<T> {
    private T value;
    private boolean set;

    public ThreadLocal() {}

    protected T initialValue() {
        return null;
    }

    public static <S> ThreadLocal<S> withInitial(java.util.function.Supplier<? extends S> supplier) {
        return new ThreadLocal<S>() {
            protected S initialValue() {
                return supplier.get();
            }
        };
    }

    public T get() {
        if (!set) {
            value = initialValue();
            set = true;
        }
        return value;
    }

    public void set(T value) {
        this.value = value;
        set = true;
    }

    public void remove() {
        value = null;
        set = false;
    }
}
