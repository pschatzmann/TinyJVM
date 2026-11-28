package java.lang.reflect;

// Wraps an exception thrown by a method or constructor called by reflection.
/**
 * Wraps an exception that was thrown by a method or constructor called through reflection.
 */
public class InvocationTargetException extends ReflectiveOperationException {
    private final Throwable target;

    public InvocationTargetException(Throwable target) {
        super((String) null);
        this.target = target;
    }

    public Throwable getTargetException() {
        return target;
    }

    public Throwable getCause() {
        return target;
    }
}
