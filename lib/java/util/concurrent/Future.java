package java.util.concurrent;

// The result of an asynchronous computation (java.util.concurrent.Future).
/**
 * The result of an asynchronous computation, which can be checked or waited for.
 */
public interface Future<V> {
    boolean cancel(boolean mayInterruptIfRunning);

    boolean isCancelled();

    boolean isDone();

    V get() throws InterruptedException, ExecutionException;

    V get(long timeout, TimeUnit unit) throws InterruptedException, ExecutionException, TimeoutException;
}
