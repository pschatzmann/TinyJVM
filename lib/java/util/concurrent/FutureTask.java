package java.util.concurrent;

// A cancellable computation whose result is taken with get() (java.util.concurrent.FutureTask).
/**
 * A cancellable computation that can be run and whose result can be waited for.
 */
public class FutureTask<V> implements Future<V>, Runnable {
    private final Callable<V> callable;
    private V result;
    private Throwable failure;
    private boolean done;
    private boolean cancelled;

    public FutureTask(Callable<V> callable) {
        if (callable == null) {
            throw new NullPointerException();
        }
        this.callable = callable;
    }

    public void run() {
        synchronized (this) {
            if (done) {
                return;
            }
        }
        V value = null;
        Throwable error = null;
        try {
            value = callable.call();
        } catch (Throwable t) {
            error = t;
        }
        synchronized (this) {
            if (!done) {
                result = value;
                failure = error;
                done = true;
            }
            notifyAll();
        }
    }

    public synchronized boolean cancel(boolean mayInterruptIfRunning) {
        if (done) {
            return false;
        }
        cancelled = true;
        done = true;
        notifyAll();
        return true;
    }

    public synchronized boolean isCancelled() {
        return cancelled;
    }

    public synchronized boolean isDone() {
        return done;
    }

    public synchronized V get() throws InterruptedException, ExecutionException {
        while (!done) {
            wait();
        }
        return report();
    }

    public synchronized V get(long timeout, TimeUnit unit)
            throws InterruptedException, ExecutionException, TimeoutException {
        long deadline = System.currentTimeMillis() + unit.toMillis(timeout);
        while (!done) {
            long left = deadline - System.currentTimeMillis();
            if (left <= 0) {
                throw new TimeoutException();
            }
            wait(left);
        }
        return report();
    }

    private V report() throws ExecutionException {
        if (cancelled) {
            throw new CancellationException();
        }
        if (failure != null) {
            throw new ExecutionException(failure);
        }
        return result;
    }
}
