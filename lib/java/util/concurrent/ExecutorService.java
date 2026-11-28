package java.util.concurrent;

import java.util.List;

// An executor that runs tasks and can be shut down (java.util.concurrent.ExecutorService).
/**
 * An executor that manages its own tasks and shutdown.
 */
public interface ExecutorService extends Executor {
    void shutdown();

    List<Runnable> shutdownNow();

    boolean isShutdown();

    boolean isTerminated();

    boolean awaitTermination(long timeout, TimeUnit unit) throws InterruptedException;

    <T> Future<T> submit(Callable<T> task);

    Future<?> submit(Runnable task);
}
