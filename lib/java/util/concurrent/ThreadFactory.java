package java.util.concurrent;

// Creates the threads of an executor (java.util.concurrent.ThreadFactory).
/**
 * Creates new threads for an executor.
 */
public interface ThreadFactory {
    Thread newThread(Runnable r);
}
